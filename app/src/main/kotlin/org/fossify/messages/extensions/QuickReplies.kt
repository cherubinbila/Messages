package org.fossify.messages.extensions

import android.content.Context
import org.fossify.commons.extensions.getSharedPrefs
import org.fossify.messages.R
import org.fossify.messages.helpers.QUICK_REPLIES
import org.json.JSONArray

/** The user's ready-made replies, in their order. Until edited, a few defaults in the app's language. */
var Context.quickReplies: List<String>
    get() {
        val json = getSharedPrefs().getString(QUICK_REPLIES, null)
            ?: return resources.getStringArray(R.array.default_quick_replies).toList()
        val array = JSONArray(json)
        return List(array.length()) { array.getString(it) }
    }
    set(replies) {
        val array = JSONArray()
        replies.map { it.trim() }.filter { it.isNotEmpty() }.distinct().forEach { array.put(it) }
        getSharedPrefs().edit().putString(QUICK_REPLIES, array.toString()).apply()
    }
