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
 * Shows a Compose screen in the app's theme, drawn edge to edge. The theme is built again each
 * time [themeKey] changes, e.g. when coming back from the color settings.
 */
fun ComponentActivity.setMessagesContent(themeKey: () -> Any? = { null }, content: @Composable () -> Unit) {
    updateSystemBars()
    setContent { MessagesTheme(themeKey(), content) }
}

/** Status and navigation bar icons light or dark to match the app's background, not the system's. */
fun ComponentActivity.updateSystemBars() {
    val transparent = Color.TRANSPARENT
    val style = if (ColorUtils.calculateLuminance(getProperBackgroundColor()) < DARK_LUMINANCE) {
        SystemBarStyle.dark(transparent)
    } else {
        SystemBarStyle.light(transparent, transparent)
    }
    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
}
