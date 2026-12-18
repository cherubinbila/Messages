package org.fossify.messages.ui.details

import org.fossify.commons.models.SimpleContact
import org.fossify.messages.helpers.SharedAttachment
import org.fossify.messages.helpers.SharedContent

/** The top of the details: photo, name, and under it the number or the group's size, and the SIM. */
class DetailsHeader(
    val name: String,
    val photoUri: String?,
    val isGroup: Boolean,
    val subtitle: String?,
    val simNumber: Int?,
    val operator: String?,
)

/** What can be done here, as the conversation allows. */
class DetailsFlags(
    val canCall: Boolean,
    val isMuted: Boolean,
    val customNotifications: Boolean,
    val canBlock: Boolean,
)

/** Everything the details show; [shared] null while it is still being read. */
class DetailsModel(
    val header: DetailsHeader,
    val participants: List<SimpleContact>,
    val shared: SharedContent?,
    val starredCount: Int,
    val scheduledCount: Int,
    val flags: DetailsFlags,
)

/** What the details' buttons do. */
@Suppress("TooManyFunctions") // One per button of the details screen
interface DetailsActions {
    fun onBack()
    fun onCall()
    fun onContact()
    fun onSearch()
    fun onMute()
    fun onAddPeople()
    fun onRename()
    fun onCopyNumber()
    fun onSeeAllMedia()
    fun onOpenAttachment(attachment: SharedAttachment)
    fun onOpenMember(contact: SimpleContact)
    fun onStarred()
    fun onScheduled()
    fun onNotifications()
    fun onBlock()
    fun onDelete()
}
