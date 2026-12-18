package org.fossify.messages.dialogs

import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.extensions.getMyFileUri
import org.fossify.commons.extensions.showErrorToast
import org.fossify.commons.extensions.toast
import org.fossify.messages.R
import org.fossify.messages.extensions.config
import org.fossify.messages.helpers.FILE_SIZE_NONE
import org.fossify.messages.ui.dialogs.DialogButton
import org.fossify.messages.ui.dialogs.showComposeDialog
import java.io.File
import java.util.Locale

/**
 * Records a voice message as AAC in an .m4a file, kept under the MMS size limit, and hands it to
 * [callback] when the user taps OK. Recording starts as soon as the dialog opens.
 */
class VoiceRecorderDialog(
    private val activity: BaseSimpleActivity,
    outputDir: File,
    private val callback: (uri: Uri, mimeType: String) -> Unit,
) {
    private val handler = Handler(Looper.getMainLooper())
    private val outputFile = File(outputDir, "voice_${System.currentTimeMillis()}.m4a")
    private var recorder: MediaRecorder? = null
    private var startedAt = 0L
    private var isDone = false
    private var close: () -> Unit = {}
    private var timeText by mutableStateOf(formatTime(0))
    private var level by mutableFloatStateOf(0f)

    private val ticker = object : Runnable {
        override fun run() {
            updateProgress()
            handler.postDelayed(this, TICK_MILLIS)
        }
    }

    init {
        activity.showComposeDialog { dismiss ->
            close = dismiss
            val view = LocalView.current
            DisposableEffect(Unit) {
                view.keepScreenOn = true
                start()
                onDispose { view.keepScreenOn = false }
            }
            AlertDialog(
                onDismissRequest = {
                    discardIfNotDone()
                    dismiss()
                },
                properties = DialogProperties(dismissOnClickOutside = false),
                confirmButton = {
                    DialogButton(activity.getString(org.fossify.commons.R.string.ok), {
                        finish()
                        dismiss()
                    })
                },
                dismissButton = {
                    DialogButton(activity.getString(org.fossify.commons.R.string.cancel), {
                        discardIfNotDone()
                        dismiss()
                    })
                },
                title = { Text(activity.getString(R.string.voice_message)) },
                text = { RecorderContent() },
            )
        }
    }

    @Composable
    private fun RecorderContent() {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            // The microphone pulses with the voice
            val pulse by animateFloatAsState(level, label = "voice level")
            val tone = MaterialTheme.colorScheme.primary.copy(alpha = QUIET_ALPHA + (1f - QUIET_ALPHA) * pulse)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(MIC_SIZE.dp)
                    .scale(1f + PULSE_SCALE * pulse)
                    .clip(CircleShape)
                    .background(tone),
            ) {
                Icon(
                    Icons.Filled.Mic,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(36.dp),
                )
            }
            Text(
                text = timeText,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(top = 20.dp),
            )
            Text(
                text = activity.getString(R.string.voice_message_recording),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    @Suppress("TooGenericExceptionCaught") // MediaRecorder throws bare RuntimeExceptions, e.g. when the mic is busy
    private fun start() {
        try {
            recorder = createRecorder().apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioChannels(1)
                setAudioSamplingRate(SAMPLING_RATE)
                setAudioEncodingBitRate(BIT_RATE)
                val sizeLimit = activity.config.mmsFileSizeLimit
                if (sizeLimit == FILE_SIZE_NONE) {
                    setMaxDuration(MAX_DURATION_MILLIS)
                } else {
                    // Leave room for the MMS headers and the container
                    setMaxFileSize(sizeLimit * SIZE_LIMIT_PERCENT / PERCENT)
                }
                setOnInfoListener { _, what, _ ->
                    if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_FILESIZE_REACHED ||
                        what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED
                    ) {
                        activity.toast(R.string.voice_message_limit_reached)
                        finish()
                        close()
                    }
                }
                setOutputFile(outputFile.absolutePath)
                prepare()
                start()
            }
            startedAt = SystemClock.elapsedRealtime()
            handler.post(ticker)
        } catch (e: Exception) {
            activity.showErrorToast(e)
            release()
            outputFile.delete()
            isDone = true
            close()
        }
    }

    @Suppress("DEPRECATION")
    private fun createRecorder(): MediaRecorder {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(activity)
        } else {
            MediaRecorder()
        }
    }

    private fun updateProgress() {
        timeText = formatTime((SystemClock.elapsedRealtime() - startedAt) / MILLIS_PER_SECOND)
        val amplitude = try {
            recorder?.maxAmplitude ?: 0
        } catch (_: IllegalStateException) {
            0
        }
        level = (amplitude.toFloat() / LOUD_AMPLITUDE).coerceIn(0f, 1f)
    }

    private fun formatTime(seconds: Long) =
        String.format(Locale.ROOT, "%d:%02d", seconds / SECONDS_PER_MINUTE, seconds % SECONDS_PER_MINUTE)

    private fun finish() {
        if (isDone) {
            return
        }
        isDone = true
        val duration = SystemClock.elapsedRealtime() - startedAt
        val stopped = stop()
        if (!stopped || duration < MIN_DURATION_MILLIS || outputFile.length() == 0L) {
            outputFile.delete()
            activity.toast(R.string.voice_message_too_short)
            return
        }
        callback(activity.getMyFileUri(outputFile), MIME_TYPE)
    }

    private fun discardIfNotDone() {
        if (!isDone) {
            isDone = true
            stop()
            outputFile.delete()
        }
        handler.removeCallbacks(ticker)
    }

    /** Returns false when nothing usable was recorded. */
    private fun stop(): Boolean {
        handler.removeCallbacks(ticker)
        val stopped = try {
            recorder?.stop()
            recorder != null
        } catch (_: RuntimeException) {
            // Thrown when stopping right after starting: no valid audio was written
            false
        }
        release()
        return stopped
    }

    private fun release() {
        recorder?.release()
        recorder = null
    }

    companion object {
        const val MIME_TYPE = "audio/mp4"
        private const val SAMPLING_RATE = 22050
        private const val BIT_RATE = 32000
        private const val MAX_DURATION_MILLIS = 10 * 60 * 1000
        private const val SIZE_LIMIT_PERCENT = 95L
        private const val PERCENT = 100L
        private const val MIN_DURATION_MILLIS = 1000L
        private const val TICK_MILLIS = 100L
        private const val MILLIS_PER_SECOND = 1000L
        private const val SECONDS_PER_MINUTE = 60L
        private const val LOUD_AMPLITUDE = 12000
        private const val QUIET_ALPHA = 0.45f
        private const val PULSE_SCALE = 0.15f
        private const val MIC_SIZE = 76
    }
}
