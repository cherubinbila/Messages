package org.fossify.messages.models

import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.DecodeSequenceMode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonContentPolymorphicSerializer
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.decodeToSequence
import kotlinx.serialization.json.encodeToStream
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.InputStream
import java.io.OutputStream

@Serializable(with = BackupSerializer::class)
sealed class MessagesBackup {
    @SerialName("backupType")
    abstract val backupType: BackupType
}

object BackupSerializer :
    JsonContentPolymorphicSerializer<MessagesBackup>(MessagesBackup::class) {
    override fun selectDeserializer(element: JsonElement): DeserializationStrategy<out MessagesBackup> {
        return when (element.jsonObject["backupType"]?.jsonPrimitive?.content) {
            "sms" -> SmsBackup.serializer()
            "mms" -> MmsBackup.serializer()
            else -> throw SerializationException("ERROR: No Serializer found. Serialization failed.")
        }
    }
}

private val backupJson = Json { encodeDefaults = true }

/**
 * Writes this message as one element of a JSON backup array. Writing the array element by element keeps
 * memory usage bounded by the largest single message instead of the whole backup.
 */
@OptIn(ExperimentalSerializationApi::class)
fun MessagesBackup.writeJsonTo(stream: OutputStream) {
    backupJson.encodeToStream(BackupSerializer, this, stream)
}

/**
 * Lazily decodes a JSON backup array one message at a time. The stream must stay open while the
 * sequence is iterated, and the sequence can only be iterated once.
 */
@OptIn(ExperimentalSerializationApi::class)
fun decodeMessagesBackup(stream: InputStream): Sequence<MessagesBackup> {
    return backupJson.decodeToSequence(stream, BackupSerializer, DecodeSequenceMode.ARRAY_WRAPPED)
}
