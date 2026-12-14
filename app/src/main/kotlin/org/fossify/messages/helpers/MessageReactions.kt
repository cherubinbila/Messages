package org.fossify.messages.helpers

import org.fossify.messages.models.Message

/** How far back a reaction looks for the message it quotes. */
private const val MAX_REACTION_LOOKBACK = 300
private const val ME = ""

/**
 * The reactions of a conversation: the reaction messages to hide, and for each message reacted to,
 * its reactions. Each person keeps only their latest reaction to a message.
 */
class ThreadReactionsSummary(
    val hiddenMessageKeys: Set<Long>,
    val reactionsByMessageKey: Map<Long, List<String>>,
    /** The reaction the user sent to each message, to be able to take it back. */
    val myReactionsByMessageKey: Map<Long, String> = emptyMap(),
)

/** Reads the reactions of [messages], given oldest first. */
fun collectReactions(messages: List<Message>): ThreadReactionsSummary {
    val hidden = HashSet<Long>()
    val bySender = HashMap<Long, LinkedHashMap<String, String>>()
    val ordinaryMessages = ArrayList<Message>()

    for (message in messages) {
        val reaction = ReactionParser.parse(message.body)
        val target = reaction?.let { findReactedMessage(ordinaryMessages, it.quotedText) }
        if (reaction == null || target == null) {
            // Not a reaction, or nothing to attach it to: keep it as an ordinary message
            ordinaryMessages.add(message)
            continue
        }

        hidden.add(message.getProviderKey())
        val sender = if (message.isReceivedMessage()) message.senderPhoneNumber else ME
        val reactions = bySender.getOrPut(target.getProviderKey()) { LinkedHashMap() }
        // Re-inserting moves a changed reaction to the end, after the older ones
        reactions.remove(sender)
        if (!reaction.isRemoval && reaction.emoji != null) {
            reactions[sender] = reaction.emoji
        }
    }

    val byMessage = bySender
        .filterValues { it.isNotEmpty() }
        .mapValues { (_, reactions) -> formatReactions(reactions.values) }
    val mine = bySender.mapNotNull { (key, reactions) -> reactions[ME]?.let { key to it } }.toMap()
    return ThreadReactionsSummary(hidden, byMessage, mine)
}

private fun findReactedMessage(messages: List<Message>, quotedText: String): Message? {
    val start = (messages.size - MAX_REACTION_LOOKBACK).coerceAtLeast(0)
    for (index in messages.indices.reversed()) {
        if (index < start) {
            break
        }
        val message = messages[index]
        if (ReactionParser.matches(quotedText, message.body)) {
            return message
        }
    }
    return null
}

/** "👍", or "👍 2" when two people sent the same reaction. */
private fun formatReactions(emojis: Collection<String>): List<String> {
    return emojis.groupingBy { it }.eachCount().map { (emoji, count) ->
        if (count > 1) "$emoji $count" else emoji
    }
}
