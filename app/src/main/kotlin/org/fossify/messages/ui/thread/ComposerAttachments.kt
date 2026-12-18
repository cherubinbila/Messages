package org.fossify.messages.ui.thread

import android.content.Intent
import androidx.compose.runtime.snapshots.SnapshotStateList
import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.extensions.toast
import org.fossify.messages.R
import org.fossify.messages.activities.VCardViewerActivity
import org.fossify.messages.extensions.config
import org.fossify.messages.extensions.isVCardMimeType
import org.fossify.messages.extensions.launchViewIntent
import org.fossify.messages.helpers.AudioPlayerManager
import org.fossify.messages.helpers.EXTRA_VCARD_URI
import org.fossify.messages.helpers.FILE_SIZE_NONE
import org.fossify.messages.helpers.ImageCompressor
import org.fossify.messages.models.AttachmentSelection
import org.fossify.messages.ui.attachments.ComposerAttachmentActions

/**
 * The attachments waiting to be sent, kept in [items] (drawn by ComposerAttachmentsRow). A picture
 * is first made small enough for an MMS, which can take a moment: it stays pending meanwhile, and
 * the message cannot be sent. [onChanged] runs after every change.
 */
class ComposerAttachments(
    private val activity: BaseSimpleActivity,
    private val items: SnapshotStateList<AttachmentSelection>,
    private val onChanged: () -> Unit,
) {
    private val compressor by lazy { ImageCompressor(activity) }

    val selections: List<AttachmentSelection> get() = items.toList()

    val actions = ComposerAttachmentActions(onOpen = ::open, onRemove = ::remove, onBroken = ::onBroken)

    fun add(attachment: AttachmentSelection) {
        items.removeAll { AttachmentSelection.areItemsTheSame(it, attachment) }
        items.add(attachment)
        prepare(attachment)
        onChanged()
    }

    fun clear() {
        items.forEach { AudioPlayerManager.release(it.uri) }
        items.clear()
        onChanged()
    }

    private fun remove(attachment: AttachmentSelection) {
        AudioPlayerManager.release(attachment.uri)
        items.removeAll { AttachmentSelection.areItemsTheSame(it, attachment) }
        onChanged()
    }

    private fun open(attachment: AttachmentSelection) {
        if (attachment.mimetype.isVCardMimeType()) {
            activity.startActivity(
                Intent(activity, VCardViewerActivity::class.java).putExtra(EXTRA_VCARD_URI, attachment.uri)
            )
        } else {
            activity.launchViewIntent(attachment.uri, attachment.mimetype, attachment.filename)
        }
    }

    private fun onBroken(attachment: AttachmentSelection) {
        activity.toast(org.fossify.commons.R.string.unknown_error_occurred)
        remove(attachment)
    }

    /** Makes a pending picture small enough for an MMS, unless no limit is set. */
    private fun prepare(attachment: AttachmentSelection) {
        if (!attachment.isPending) {
            return
        }
        val limit = activity.config.mmsFileSizeLimit
        if (limit == FILE_SIZE_NONE) {
            replace(attachment.copy(isPending = false))
            return
        }
        compressor.compressImage(attachment.uri, limit) { compressedUri ->
            activity.runOnUiThread {
                if (compressedUri == null) {
                    activity.toast(R.string.compress_error)
                    remove(attachment)
                } else {
                    replace(attachment.copy(uri = compressedUri, isPending = false))
                    onChanged()
                }
            }
        }
    }

    /** Puts the new state of an attachment in its place, unless it was taken away meanwhile. */
    private fun replace(attachment: AttachmentSelection) {
        val index = items.indexOfFirst { AttachmentSelection.areItemsTheSame(it, attachment) }
        if (index != -1) {
            items[index] = attachment
        }
    }
}
