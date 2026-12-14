package org.fossify.messages.dialogs

import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.WindowManager
import androidx.appcompat.app.AlertDialog
import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.getAlertDialogBuilder
import org.fossify.commons.extensions.getContrastColor
import org.fossify.commons.extensions.getMyFileUri
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.setupDialogStuff
import org.fossify.commons.extensions.showErrorToast
import org.fossify.commons.extensions.toast
import org.fossify.messages.R
import org.fossify.messages.databinding.DialogVoiceRecorderBinding
import org.fossify.messages.extensions.config
import org.fossify.messages.helpers.FILE_SIZE_NONE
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
    private val binding = DialogVoiceRecorderBinding.inflate(activity.layoutInflater)
    private val handler = Handler(Looper.getMainLooper())
    private val outputFile = File(outputDir, "voice_${System.currentTimeMillis()}.m4a")
    private var recorder: MediaRecorder? = null
    private var startedAt = 0L
    private var dialog: AlertDialog? = null
    private var isDone = false

    private val ticker = object : Runnable {
        override fun run() {
            updateProgress()
            handler.postDelayed(this, TICK_MILLIS)
        }
    }

    init {
        val primaryColor = activity.getProperPrimaryColor()
        binding.voiceRecorderMic.background.applyColorFilter(primaryColor)
        binding.voiceRecorderMic.applyColorFilter(primaryColor.getContrastColor())

        activity.getAlertDialogBuilder()
            .setPositiveButton(org.fossify.commons.R.string.ok) { _, _ -> finish() }
            .setNegativeButton(org.fossify.commons.R.string.cancel, null)
            .apply {
                activity.setupDialogStuff(binding.root, this, R.string.voice_message) { alertDialog ->
                    dialog = alertDialog
                    alertDialog.setCanceledOnTouchOutside(false)
                    alertDialog.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    alertDialog.setOnDismissListener { discardIfNotDone() }
                    start()
                }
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
                        dialog?.dismiss()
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
            dialog?.dismiss()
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
        val seconds = (SystemClock.elapsedRealtime() - startedAt) / MILLIS_PER_SECOND
        binding.voiceRecorderTime.text =
            String.format(Locale.ROOT, "%d:%02d", seconds / SECONDS_PER_MINUTE, seconds % SECONDS_PER_MINUTE)

        // The microphone pulses with the voice
        val amplitude = try {
            recorder?.maxAmplitude ?: 0
        } catch (_: IllegalStateException) {
            0
        }
        val level = (amplitude.toFloat() / LOUD_AMPLITUDE).coerceIn(0f, 1f)
        binding.voiceRecorderMic.alpha = QUIET_ALPHA + (1f - QUIET_ALPHA) * level
    }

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
    }
}
