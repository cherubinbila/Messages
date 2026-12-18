package org.fossify.messages.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.messages.helpers.SimBadgeDrawable

private const val SIM_WIDTH_RATIO = 0.8f

/** The drawing of a SIM card with its number on it, [height] tall. */
@Composable
fun SimBadge(number: String, modifier: Modifier = Modifier, height: Dp = 15.dp) {
    val context = LocalContext.current
    val heightPx = with(LocalDensity.current) { height.roundToPx() }
    val bitmap = remember(number, heightPx) {
        SimBadgeDrawable(context, number, context.getProperTextColor())
            .toBitmap((heightPx * SIM_WIDTH_RATIO).toInt(), heightPx)
            .asImageBitmap()
    }
    Image(bitmap, contentDescription = null, modifier = modifier.size(height * SIM_WIDTH_RATIO, height))
}
