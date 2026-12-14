package org.fossify.messages.ui.thread

import android.content.Intent
import android.view.LayoutInflater
import android.widget.ImageView
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.fossify.messages.helpers.getSentStatusIcon
import org.fossify.messages.helpers.getMessageInfoText
import androidx.compose.material3.Text
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.res.painterResource
import android.graphics.drawable.Drawable
import com.bumptech.glide.request.target.Target
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.load.resource.bitmap.DownsampleStrategy
import com.bumptech.glide.load.resource.bitmap.FitCenter
import com.bumptech.glide.request.RequestOptions
import kotlinx.coroutines.launch
import org.fossify.messages.activities.VCardViewerActivity
import org.fossify.messages.adapters.BubblePosition
import org.fossify.messages.databinding.ItemAttachmentAudioBinding
import org.fossify.messages.databinding.ItemAttachmentDocumentBinding
import org.fossify.messages.databinding.ItemAttachmentVcardBinding
import org.fossify.messages.databinding.ItemMessageTextBinding
import org.fossify.messages.extensions.getContactFromAddress
import org.fossify.messages.extensions.isImageMimeType
import org.fossify.messages.extensions.isPlayableAudioMimeType
import org.fossify.messages.extensions.isVCardMimeType
import org.fossify.messages.extensions.isVideoMimeType
import org.fossify.messages.extensions.launchViewIntent
import org.fossify.messages.extensions.startContactDetailsIntent
import org.fossify.messages.helpers.EXTRA_VCARD_URI
import org.fossify.messages.helpers.EmojiDetector
import org.fossify.messages.helpers.MessageLinkActions
import org.fossify.messages.helpers.setupAudio
import org.fossify.messages.helpers.setupDocumentPreview
import org.fossify.messages.helpers.setupVCardPreview
import org.fossify.messages.models.Attachment
import org.fossify.messages.models.Message
import org.fossify.messages.ui.Avatar
import kotlin.math.abs
import kotlin.math.roundToInt

/** Where a received bubble starts: after the side margin, the sender photo and a gap. */
val RECEIVED_BUBBLE_START: Dp = 56.dp

private val AVATAR_SIZE = 36.dp
private val BIG_RADIUS = 20.dp
private val SMALL_RADIUS = 5.dp
private val REPLY_TRIGGER = 56.dp
private val REPLY_MAX = 80.dp
private const val MAX_BUBBLE_WIDTH = 0.8f
private const val SELECTED_ALPHA = 0.15f
private const val MAX_MEDIA_HEIGHT_RATIO = 3
private const val INFO_SCALE = 0.75f

/**
 * One message: the sender photo once per group, its attachments, and its text in a bubble shaped
 * by its place in the group. A tap opens or, while selecting, selects it; a long press selects it;
 * a swipe to the right replies to it.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MessageItem(
    message: Message,
    position: BubblePosition,
    controller: ThreadMessagesController,
    textSize: TextUnit,
    version: Int,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val isReceived = message.isReceivedMessage()
    val startsGroup = position == BubblePosition.SINGLE || position == BubblePosition.FIRST
    val endsGroup = position == BubblePosition.SINGLE || position == BubblePosition.LAST
    val isSelected = controller.isSelected(message)
    val onClick = {
        if (controller.isSelecting()) controller.toggleSelection(message) else controller.onItemClick(message)
    }
    val onLongClick = { controller.toggleSelection(message) }
    val maxWidth = (LocalConfiguration.current.screenWidthDp * MAX_BUBBLE_WIDTH).dp

    val swipe = rememberReplySwipe(enabled = message.body.isNotBlank() && !controller.isSelecting()) {
        controller.onReply(message)
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(if (isSelected) colors.primary.copy(alpha = SELECTED_ALPHA) else Color.Transparent)
            .padding(top = if (startsGroup) 10.dp else 2.dp)
            .then(swipe.gestures),
    ) {
        if (swipe.offset.value > 0f) {
            Icon(
                Icons.AutoMirrored.Filled.Reply,
                contentDescription = null,
                tint = colors.onBackground,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 16.dp)
                    .alpha((swipe.offset.value / swipe.trigger).coerceIn(0f, 1f))
                    .size(24.dp),
            )
        }
        Row(
            modifier = Modifier
                .offset { IntOffset(swipe.offset.value.roundToInt(), 0) }
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            horizontalArrangement = if (isReceived) Arrangement.Start else Arrangement.End,
            verticalAlignment = Alignment.Bottom,
        ) {
            if (isReceived) {
                SenderPhoto(message, visible = endsGroup)
                Spacer(Modifier.width(8.dp))
            }
            Column(
                modifier = Modifier.widthIn(max = maxWidth),
                horizontalAlignment = if (isReceived) Alignment.Start else Alignment.End,
            ) {
                message.attachment?.attachments.orEmpty().forEach { attachment ->
                    Attachment(attachment, controller, maxWidth, onClick, onLongClick)
                }
                if (message.body.isNotEmpty()) {
                    TextBubble(message, controller, isReceived, startsGroup, textSize, version, onClick, onLongClick)
                } else if (!message.attachment?.attachments.isNullOrEmpty()) {
                    // With no text, the time and the sending state go under the attachments
                    AttachmentInfo(message, textSize)
                }
            }
        }
    }
}

@Composable
private fun AttachmentInfo(message: Message, textSize: TextUnit) {
    val context = LocalContext.current
    val info = remember(message) { context.getMessageInfoText(message) }
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(text = info, fontSize = textSize * INFO_SCALE, color = color)
        message.getSentStatusIcon()?.let {
            Icon(
                painter = painterResource(it),
                contentDescription = null,
                tint = color,
                modifier = Modifier.padding(start = 3.dp).size(14.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TextBubble(
    message: Message,
    controller: ThreadMessagesController,
    isReceived: Boolean,
    startsGroup: Boolean,
    textSize: TextUnit,
    version: Int,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val density = LocalDensity.current
    val hasBubble = !EmojiDetector.isBigEmojiMessage(message.body)
    val bubbleColor = if (isReceived) colors.surfaceVariant else colors.primary
    val onBubble = if (isReceived || !hasBubble) colors.onBackground else colors.onPrimary
    val senderSideTop = if (startsGroup) BIG_RADIUS else SMALL_RADIUS
    val shape = if (isReceived) {
        RoundedCornerShape(senderSideTop, BIG_RADIUS, BIG_RADIUS, SMALL_RADIUS)
    } else {
        RoundedCornerShape(BIG_RADIUS, senderSideTop, SMALL_RADIUS, BIG_RADIUS)
    }
    val linkActions = remember { MessageLinkActions(context as android.app.Activity) }
    val style = BubbleTextStyle(
        textColor = onBubble.toArgb(),
        linkColor = if (isReceived) colors.primary.toArgb() else onBubble.toArgb(),
        infoColor = onBubble.toArgb(),
        textSizePx = with(density) { textSize.toPx() },
    )
    val bubbleModifier = if (hasBubble) Modifier.clip(shape).background(bubbleColor) else Modifier
    Box(bubbleModifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)) {
        AndroidView(
            factory = { ItemMessageTextBinding.inflate(LayoutInflater.from(it)).root },
            // Given, so the list reuses the bubble's views for the next message instead of making new ones
            onReset = {},
            update = { view ->
                // Read so that a style change binds the text again
                version.hashCode()
                ItemMessageTextBinding.bind(view)
                    .bindMessageText(message, controller, linkActions, style, onClick, onLongClick)
            },
        )
    }
}

@Composable
private fun SenderPhoto(message: Message, visible: Boolean) {
    if (!visible) {
        Spacer(Modifier.width(AVATAR_SIZE))
        return
    }
    val context = LocalContext.current
    Avatar(
        name = message.senderName,
        photoUri = message.senderPhotoUri,
        isGroup = false,
        size = AVATAR_SIZE,
        modifier = Modifier.clickable {
            val number = message.getSender()?.phoneNumbers?.firstOrNull()?.normalizedNumber ?: return@clickable
            val activity = context as org.fossify.commons.activities.BaseSimpleActivity
            activity.getContactFromAddress(number) { contact ->
                if (contact != null) activity.startContactDetailsIntent(contact)
            }
        },
    )
}

/** An attachment of a message, drawn by the same views as before, opened or selected on tap. */
@Composable
private fun Attachment(
    attachment: Attachment,
    controller: ThreadMessagesController,
    maxWidth: Dp,
    onSelect: () -> Unit,
    onLongClick: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context as org.fossify.commons.activities.BaseSimpleActivity
    val uri = attachment.getUri()
    val mimetype = attachment.mimetype
    val open = {
        if (controller.isSelecting()) onSelect() else activity.launchViewIntent(uri, mimetype, attachment.filename)
    }
    Box(Modifier.padding(vertical = 2.dp)) {
        when {
            mimetype.isImageMimeType() || mimetype.isVideoMimeType() -> {
                val maxWidthPx = with(LocalDensity.current) { maxWidth.roundToPx() }
                var failed by remember(uri) { mutableStateOf(false) }
                if (failed) {
                    // A picture that can't be read takes no room, as before
                    return@Box
                }
                AndroidView(
                    factory = { ImageView(it).apply { adjustViewBounds = true } },
                    // The picture goes back to Glide as soon as it leaves the screen
                    onReset = ::clearPicture,
                    onRelease = ::clearPicture,
                    update = { image ->
                        image.setOnClickListener { open() }
                        image.setOnLongClickListener {
                            onLongClick()
                            true
                        }
                        Glide.with(image)
                            .load(uri)
                            .apply(
                                RequestOptions()
                                    .diskCacheStrategy(DiskCacheStrategy.RESOURCE)
                                    .transform(FitCenter())
                            )
                            .dontAnimate()
                            .override(maxWidthPx, maxWidthPx * MAX_MEDIA_HEIGHT_RATIO)
                            .downsample(DownsampleStrategy.AT_MOST)
                            .listener(object : RequestListener<Drawable> {
                                override fun onLoadFailed(
                                    e: GlideException?,
                                    model: Any?,
                                    target: Target<Drawable>,
                                    isFirstResource: Boolean,
                                ): Boolean {
                                    failed = true
                                    return false
                                }

                                override fun onResourceReady(
                                    resource: Drawable,
                                    model: Any,
                                    target: Target<Drawable>,
                                    dataSource: DataSource,
                                    isFirstResource: Boolean,
                                ) = false
                            })
                            .into(image)
                    },
                    modifier = Modifier.widthIn(max = maxWidth).clip(RoundedCornerShape(16.dp)),
                )
                if (mimetype.isVideoMimeType()) {
                    Icon(
                        Icons.Filled.PlayCircle,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.align(Alignment.Center).size(48.dp),
                    )
                }
            }

            mimetype.isPlayableAudioMimeType() -> AndroidView(
                factory = { ItemAttachmentAudioBinding.inflate(LayoutInflater.from(it)).root },
                update = { view ->
                    ItemAttachmentAudioBinding.bind(view).setupAudio(
                        uri = uri,
                        onOpenWith = { activity.launchViewIntent(uri, mimetype, attachment.filename) },
                        onSelect = onSelect,
                        onLongClick = onLongClick,
                        isSelecting = { controller.isSelecting() },
                    )
                },
            )

            mimetype.isVCardMimeType() -> AndroidView(
                factory = { ItemAttachmentVcardBinding.inflate(LayoutInflater.from(it)).root },
                update = { view ->
                    ItemAttachmentVcardBinding.bind(view).setupVCardPreview(
                        activity = activity,
                        uri = uri,
                        onClick = {
                            if (controller.isSelecting()) {
                                onSelect()
                            } else {
                                activity.startActivity(
                                    Intent(activity, VCardViewerActivity::class.java).putExtra(EXTRA_VCARD_URI, uri)
                                )
                            }
                        },
                        onLongClick = onLongClick,
                    )
                },
            )

            else -> AndroidView(
                factory = { ItemAttachmentDocumentBinding.inflate(LayoutInflater.from(it)).root },
                onReset = {},
                update = { view ->
                    ItemAttachmentDocumentBinding.bind(view).setupDocumentPreview(
                        uri = uri,
                        title = attachment.filename,
                        mimeType = mimetype,
                        onClick = open,
                        onLongClick = onLongClick,
                    )
                },
            )
        }
    }
}

private fun clearPicture(image: ImageView) {
    // The application's Glide, which still works while the screen is being destroyed
    Glide.with(image.context.applicationContext).clear(image)
}

/** The state of the swipe that replies to a message: how far it moved, and its gesture. */
class ReplySwipe(val offset: Animatable<Float, *>, val trigger: Float, val gestures: Modifier)

/**
 * A swipe to the right that follows the finger a short way and replies once pulled far enough;
 * the row then springs back. It takes over from the text only when the finger clearly moves
 * sideways, so scrolling, taps and long presses keep working.
 */
@Composable
private fun rememberReplySwipe(enabled: Boolean, onReply: () -> Unit): ReplySwipe {
    val density = LocalDensity.current
    val trigger = with(density) { REPLY_TRIGGER.toPx() }
    val max = with(density) { REPLY_MAX.toPx() }
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    if (!enabled) {
        return ReplySwipe(offset, trigger, Modifier)
    }
    val gestures = Modifier.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var armed = false
            trackSidewaysDrag(down.id) { totalX ->
                val value = totalX.coerceIn(0f, max)
                scope.launch { offset.snapTo(value) }
                if (value >= trigger != armed) {
                    armed = value >= trigger
                    if (armed) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                }
            }
            if (armed) onReply()
            scope.launch { offset.animateTo(0f) }
        }
    }
    return ReplySwipe(offset, trigger, gestures)
}

/**
 * Follows a finger until it lifts, and once it clearly moves to the right rather than up or down,
 * takes the gesture over (the text then gets a cancel) and reports how far it went past the slop.
 */
private suspend fun AwaitPointerEventScope.trackSidewaysDrag(pointerId: PointerId, onDrag: (Float) -> Unit) {
    var totalX = 0f
    var totalY = 0f
    var dragging = false
    while (true) {
        val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == pointerId }
        if (change == null || !change.pressed) {
            return
        }
        val delta = change.positionChange()
        totalX += delta.x
        totalY += delta.y
        val slop = viewConfiguration.touchSlop
        dragging = dragging || (totalX > slop && abs(totalX) > abs(totalY) * 2)
        if (dragging) {
            change.consume()
            onDrag(totalX - slop)
        }
    }
}
