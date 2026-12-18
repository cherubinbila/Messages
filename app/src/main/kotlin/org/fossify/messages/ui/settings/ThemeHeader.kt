package org.fossify.messages.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import org.fossify.messages.R

private const val DIMMED_ALPHA = 0.4f
private const val RGB_MASK = 0xFFFFFF

/** A theme offered as a tile: its name, and the page and bubble colors it draws. */
class ThemeTile(val id: Int, val label: String, val background: Int, val bubble: Int)

/** What the top of "Colors and theme" shows; [materialYou] null where the system has no such colors. */
class ThemeHeaderModel(
    val tiles: List<ThemeTile>,
    val selectedTile: Int,
    val swatches: List<Int>,
    val primary: Int,
    val materialYou: Boolean?,
)

/** What the taps at the top of "Colors and theme" do. */
class ThemeHeaderActions(
    val onTile: (Int) -> Unit,
    val onSwatch: (Int) -> Unit,
    val onOtherColor: () -> Unit,
    val onMaterialYou: (Boolean) -> Unit,
)

/**
 * The top of "Colors and theme": the bubbles as they look now, the themes as small tiles, then the
 * main color as round swatches, with the wallpaper's colors on Android 12 and later.
 */
@Composable
fun ThemeHeader(
    model: ThemeHeaderModel,
    actions: ThemeHeaderActions,
    textSize: TextUnit,
    time: String,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = modifier) {
        SettingsPreview(textSize = textSize, time = time)
        HeaderCard(stringResource(R.string.theme_label)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                model.tiles.forEach { tile ->
                    val selected = tile.id == model.selectedTile
                    ThemeTileButton(
                        tile = tile,
                        selected = selected,
                        onClick = { actions.onTile(tile.id) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        HeaderCard(stringResource(org.fossify.commons.R.string.primary_color)) {
            val dimmed = model.materialYou == true
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().alpha(if (dimmed) DIMMED_ALPHA else 1f),
            ) {
                model.swatches.forEach { color ->
                    Swatch(color, selected = !dimmed && color == model.primary) { actions.onSwatch(color) }
                }
                OtherColorButton(actions.onOtherColor)
            }
            model.materialYou?.let { isOn ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .toggleable(isOn, role = Role.Switch, onValueChange = actions.onMaterialYou)
                        .padding(vertical = 6.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.wallpaper_colors), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = stringResource(R.string.wallpaper_colors_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(checked = isOn, onCheckedChange = null)
                }
            }
        }
    }
}

@Composable
private fun HeaderCard(label: String, content: @Composable () -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceVariant) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary,
            )
            content()
        }
    }
}

@Composable
private fun ThemeTileButton(tile: ThemeTile, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val ring = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .border(2.dp, ring, RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.background)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(6.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(tile.background))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp),
        ) {
            Box(Modifier.fillMaxWidth(0.6f).height(7.dp).clip(CircleShape).background(Color(tile.bubble)))
            Box(
                Modifier
                    .align(Alignment.End)
                    .fillMaxWidth(0.5f)
                    .height(7.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
        Text(
            text = tile.label,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 5.dp),
        )
    }
}

@Composable
private fun Swatch(color: Int, selected: Boolean, onClick: () -> Unit) {
    val ring = if (selected) Color(color) else Color.Transparent
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(36.dp)
            .border(2.dp, ring, CircleShape)
            .clip(CircleShape)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = "#%06X".format(color and RGB_MASK) },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(28.dp).clip(CircleShape).background(Color(color)),
        ) {
            if (selected) Icon(Icons.Filled.Check, null, Modifier.size(18.dp), tint = Color.White)
        }
    }
}

@Composable
private fun OtherColorButton(onClick: () -> Unit) {
    val label = stringResource(R.string.other_color)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.background)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
    ) {
        Icon(Icons.Filled.Add, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
