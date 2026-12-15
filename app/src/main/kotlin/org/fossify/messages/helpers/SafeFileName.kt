package org.fossify.messages.helpers

import java.io.File

/**
 * The bare name of a file named by another app, safe to store in the app's own folders: only its
 * last part, never empty, "." or "..". Null when nothing safe is left.
 */
fun safeFontName(name: String): String? {
    val bare = File(name.replace('\\', '/')).name.trim()
    return bare.takeUnless { it.isEmpty() || it == "." || it == ".." }
}
