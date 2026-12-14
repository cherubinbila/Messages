package org.fossify.messages.ui

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.core.graphics.ColorUtils
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.messages.ui.theme.MessagesTheme

private const val DARK_LUMINANCE = 0.5

/**
 * Shows a Compose screen in the app's theme, drawn edge to edge, with status and navigation bar
 * icons light or dark to match the app's background rather than the system's.
 */
fun ComponentActivity.setMessagesContent(content: @Composable () -> Unit) {
    val transparent = Color.TRANSPARENT
    val style = if (ColorUtils.calculateLuminance(getProperBackgroundColor()) < DARK_LUMINANCE) {
        SystemBarStyle.dark(transparent)
    } else {
        SystemBarStyle.light(transparent, transparent)
    }
    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    setContent { MessagesTheme(content) }
}
