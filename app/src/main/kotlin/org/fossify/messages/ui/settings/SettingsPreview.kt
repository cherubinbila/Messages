package org.fossify.messages.ui.settings

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import org.fossify.messages.R

private const val BUBBLE_WIDTH_RATIO = 0.62f
private const val TIME_SCALE = 0.7f
private const val TIME_ALPHA = 0.85f
private const val PILL_SCALE = 0.72f

/** Two bubbles in the current colors and text size, at the top of the "Appearance" page. */
@Composable
fun SettingsPreview(textSize: TextUnit, time: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val screenWidth = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
    val maxBubble = screenWidth * BUBBLE_WIDTH_RATIO
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, colors.surfaceVariant, MaterialTheme.shapes.large)
            .background(colors.background, MaterialTheme.shapes.large)
            .padding(14.dp),
    ) {
        Text(
            text = stringResource(org.fossify.commons.R.string.today),
            fontSize = textSize * PILL_SCALE,
            fontWeight = FontWeight.Medium,
            color = colors.onSurfaceVariant,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .background(colors.surfaceVariant, CircleShape)
                .padding(horizontal = 10.dp, vertical = 3.dp),
        )
        Text(
            text = stringResource(R.string.preview_received_message),
            fontSize = textSize,
            color = colors.onSurface,
            modifier = Modifier
                .widthIn(max = maxBubble)
                .background(colors.surfaceVariant, RoundedCornerShape(18.dp, 18.dp, 18.dp, 5.dp))
                .padding(horizontal = 11.dp, vertical = 7.dp),
        )
        Row(
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier
                .align(Alignment.End)
                .widthIn(max = maxBubble)
                .background(colors.primary, RoundedCornerShape(18.dp, 18.dp, 5.dp, 18.dp))
                .padding(horizontal = 11.dp, vertical = 7.dp),
        ) {
            Text(
                text = stringResource(R.string.preview_sent_message),
                fontSize = textSize,
                color = colors.onPrimary,
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = time,
                fontSize = textSize * TIME_SCALE,
                color = colors.onPrimary.copy(alpha = TIME_ALPHA),
            )
        }
    }
}

