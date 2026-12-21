package org.fossify.messages.ui.theme

import org.fossify.commons.helpers.FontHelper
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.material3.Typography
import android.graphics.Typeface
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import android.content.Context
import org.fossify.commons.extensions.getContrastColor
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.messages.helpers.getSurfaceColor

private const val DARK_LUMINANCE = 0.5f
private const val MUTED_TEXT_ALPHA = 0.7f
private const val OUTLINE_ALPHA = 0.25f
private const val CONTAINER_ALPHA = 0.3f

/**
 * The app's Material 3 theme, built from the colors chosen in "Customize colors" (which already
 * follow the wallpaper with the system theme): the main color, the background and text, and the
 * single surface color laid on the background everywhere. A new [key] builds it again.
 */
@Composable
fun MessagesTheme(key: Any? = null, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val colorScheme = remember(context, key) { context.messagesColorScheme() }
    val typography = remember(context, key) { context.messagesTypography() }
    MaterialTheme(colorScheme = colorScheme, typography = typography, shapes = MessagesShapes) {
        // Text and icons drawn outside a Surface take the theme's text color, not black, which
        // could not be read on dark pages
        CompositionLocalProvider(LocalContentColor provides colorScheme.onSurface, content = content)
    }
}

private val MessagesShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private fun Context.messagesColorScheme(): ColorScheme {
    val primary = Color(getProperPrimaryColor())
    val onPrimary = Color(getProperPrimaryColor().getContrastColor())
    val background = Color(getProperBackgroundColor())
    val text = Color(getProperTextColor())
    val surface = Color(getSurfaceColor())
    val muted = text.copy(alpha = MUTED_TEXT_ALPHA)
    // Material's own pink and purple tones never show: every soft container is the main color, lightly
    val softPrimary = primary.copy(alpha = CONTAINER_ALPHA).compositeOver(background)
    val base = if (background.luminance() < DARK_LUMINANCE) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primary,
        onPrimaryContainer = onPrimary,
        secondary = primary,
        onSecondary = onPrimary,
        secondaryContainer = softPrimary,
        onSecondaryContainer = text,
        tertiary = primary,
        onTertiary = onPrimary,
        tertiaryContainer = softPrimary,
        onTertiaryContainer = text,
        background = background,
        onBackground = text,
        surface = background,
        onSurface = text,
        surfaceVariant = surface,
        onSurfaceVariant = muted,
        surfaceContainerLowest = background,
        surfaceContainerLow = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = surface,
        surfaceContainerHighest = surface,
        outline = text.copy(alpha = OUTLINE_ALPHA),
        outlineVariant = surface,
    )
}

/** Material's type scale in the font chosen in "Colors and theme" (Fossify's font setting). */
private fun Context.messagesTypography(): Typography {
    val base = Typography()
    val typeface = FontHelper.getTypeface(this)
    if (typeface == Typeface.DEFAULT) {
        return base
    }
    val family = FontFamily(typeface)
    return base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = family),
        displayMedium = base.displayMedium.copy(fontFamily = family),
        displaySmall = base.displaySmall.copy(fontFamily = family),
        headlineLarge = base.headlineLarge.copy(fontFamily = family),
        headlineMedium = base.headlineMedium.copy(fontFamily = family),
        headlineSmall = base.headlineSmall.copy(fontFamily = family),
        titleLarge = base.titleLarge.copy(fontFamily = family),
        titleMedium = base.titleMedium.copy(fontFamily = family),
        titleSmall = base.titleSmall.copy(fontFamily = family),
        bodyLarge = base.bodyLarge.copy(fontFamily = family),
        bodyMedium = base.bodyMedium.copy(fontFamily = family),
        bodySmall = base.bodySmall.copy(fontFamily = family),
        labelLarge = base.labelLarge.copy(fontFamily = family),
        labelMedium = base.labelMedium.copy(fontFamily = family),
        labelSmall = base.labelSmall.copy(fontFamily = family),
    )
}
