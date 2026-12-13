package org.fossify.messages.interfaces

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import org.fossify.messages.models.SpamMessage

@Dao
interface SpamMessagesDao {
    @Insert
    fun insert(spamMessage: SpamMessage): Long

    @Query("SELECT * FROM spam_messages ORDER BY date DESC")
    fun getAll(): List<SpamMessage>

    @Query("SELECT COUNT(*) FROM spam_messages")
    fun getCount(): Int

    @Query("DELETE FROM spam_messages WHERE id = :id")
    fun delete(id: Long): Int

    @Query("DELETE FROM spam_messages")
    fun deleteAll(): Int

    @Query("DELETE FROM spam_messages WHERE date < :timestamp")
    fun deleteOlderThan(timestamp: Long): Int
}
