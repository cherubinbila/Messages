package org.fossify.messages.helpers

import org.fossify.messages.extensions.isImageMimeType
import org.fossify.messages.extensions.isVCardMimeType
import org.fossify.messages.extensions.isVideoMimeType

/** An attachment of a conversation, with when its message came. */
data class SharedAttachment(val uri: String, val mimetype: String, val filename: String, val date: Int)

/** What a conversation holds besides its text, newest first. */
class SharedContent(
    val media: List<SharedAttachment>,
    val files: List<SharedAttachment>,
    val contacts: List<SharedAttachment>,
    val links: List<String>,
) {
    val isEmpty get() = media.isEmpty() && files.isEmpty() && contacts.isEmpty() && links.isEmpty()
}

// The parts an MMS carries for itself, which are no attachment the user sent
private val MMS_PARTS = setOf("text/plain", "application/smil")
private val LINK = Regex("""(?i)\b(?:https?://|www\.)[^\s<>"]+""")
private const val LINK_TRAIL = ".,;:!?)]}»'\""

/**
 * Sorts a conversation's [attachments] into pictures and videos, contacts and other files, and
 * finds the links in its message [bodies], each list newest first and links only once.
 */
fun collectSharedContent(attachments: List<SharedAttachment>, bodies: List<Pair<Int, String>>): SharedContent {
    val shared = attachments.filter { it.mimetype.lowercase() !in MMS_PARTS }.sortedByDescending { it.date }
    val media = shared.filter { it.mimetype.isImageMimeType() || it.mimetype.isVideoMimeType() }
    val contacts = shared.filter { it.mimetype.isVCardMimeType() }
    val files = shared - media.toSet() - contacts.toSet()
    val links = bodies.sortedByDescending { it.first }
        .flatMap { (_, body) -> LINK.findAll(body).map { match -> match.value.trimEnd { it in LINK_TRAIL } }.toList() }
        .distinct()
    return SharedContent(media, files, contacts, links)
}
