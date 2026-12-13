package org.fossify.messages.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** An incoming SMS that was blocked, kept aside instead of being dropped. Dates are in milliseconds. */
@Entity(tableName = "spam_messages")
data class SpamMessage(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long? = null,
    @ColumnInfo(name = "address") val address: String,
    @ColumnInfo(name = "body") val body: String,
    @ColumnInfo(name = "date") val date: Long,
    @ColumnInfo(name = "date_sent", defaultValue = "0") val dateSent: Long,
    @ColumnInfo(name = "subscription_id") val subscriptionId: Int,
    @ColumnInfo(name = "reason") val reason: Int
) {
    companion object {
        const val REASON_BLOCKED_KEYWORD = 1
        const val REASON_BLOCKED_NUMBER = 2
        const val REASON_UNKNOWN_NUMBER = 3
    }
}
