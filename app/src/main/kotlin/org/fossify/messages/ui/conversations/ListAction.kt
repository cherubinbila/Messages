package org.fossify.messages.ui.conversations

/** The entries of the list's menu, and the actions on the selected conversations. */
enum class ListAction {
    // Menu
    RECYCLE_BIN, ARCHIVED, SPAM, STARRED, SETTINGS, ABOUT,

    // Selection
    PIN, UNPIN, ARCHIVE, DELETE, MARK_READ, MARK_UNREAD, MUTE, UNMUTE,
    BLOCK, DIAL, COPY_NUMBER, ADD_TO_CONTACTS, RENAME, DETAILS, SELECT_ALL,
}
