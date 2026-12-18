package org.fossify.messages.ui.settings

/** One line of a settings page; [id] is the setting's id, which the settings search points to. */
sealed interface SettingEntry {
    val id: Int
}

/**
 * A setting with its name and plain explanation, then on the right either its [value] in the main
 * color or, when [checked] is set, a switch.
 */
class SettingItem(
    override val id: Int,
    val title: String,
    val hint: String? = null,
    val value: String? = null,
    val checked: Boolean? = null,
    val avatar: SettingAvatar? = null,
    val onClick: () -> Unit,
) : SettingEntry {
    /** What a long press does, if anything. */
    var onLongClick: (() -> Unit)? = null

    /** A color shown as a round swatch on the right, for a setting that is a color. */
    var swatch: Int? = null
}

/** The round photo, or initials, shown before a setting about a person; [photoData] for a card's own photo. */
class SettingAvatar(val name: String, val photoUri: String?, val photoData: ByteArray? = null)

/** A setting picked among a few [options] shown side by side, like the text size. */
class SettingSegments(
    override val id: Int,
    val title: String,
    val options: List<SegmentOption>,
    val selected: Int,
    val onSelect: (Int) -> Unit,
) : SettingEntry

/**
 * One choice of a [SettingSegments]: its [value] and [label]. With [sampleSizeSp] it is drawn as an
 * "A" of that size, [label] being only spoken; without, as its [label].
 */
class SegmentOption(val value: Int, val label: String, val sampleSizeSp: Float? = null)

/**
 * A group of settings shown as one rounded card, under its [label] when it has one. With
 * [onMove], each line has a handle to drag it elsewhere in the card; [onMove] then gets the line's
 * old and new positions.
 */
class SettingsSection(
    val label: String?,
    val entries: List<SettingEntry>,
    val onMove: ((from: Int, to: Int) -> Unit)? = null,
)
