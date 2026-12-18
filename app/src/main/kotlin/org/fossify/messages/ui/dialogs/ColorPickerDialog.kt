package org.fossify.messages.ui.dialogs

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.fossify.messages.R

private const val HUE_MAX = 360f
private const val HSV_PARTS = 3
private const val RGB_MASK = 0xFFFFFF

/**
 * Picks a color: a tap on one of [presets], or any color with its hue, saturation and brightness.
 * [onPick] gets it as an ARGB int.
 */
fun Activity.showColorPicker(title: String, initial: Int, presets: List<Int>, onPick: (Int) -> Unit) {
    showComposeDialog { dismiss ->
        ColorPickerDialog(title, initial, presets, onDismiss = dismiss) {
            dismiss()
            onPick(it)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorPickerDialog(
    title: String,
    initial: Int,
    presets: List<Int>,
    onDismiss: () -> Unit,
    onPick: (Int) -> Unit,
) {
    val start = remember { FloatArray(HSV_PARTS).also { android.graphics.Color.colorToHSV(initial, it) } }
    var hue by remember { mutableFloatStateOf(start[0]) }
    var saturation by remember { mutableFloatStateOf(start[1]) }
    var brightness by remember { mutableFloatStateOf(start[2]) }
    val color = android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, brightness))
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            DialogButton(stringResource(org.fossify.commons.R.string.ok), { onPick(color) })
        },
        dismissButton = {
            DialogButton(stringResource(org.fossify.commons.R.string.cancel), onDismiss)
        },
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(color))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    presets.forEach { preset ->
                        Box(
                            Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(preset))
                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                .clickable(role = Role.Button) {
                                    val hsv = FloatArray(HSV_PARTS)
                                    android.graphics.Color.colorToHSV(preset, hsv)
                                    hue = hsv[0]
                                    saturation = hsv[1]
                                    brightness = hsv[2]
                                }
                                .semantics { contentDescription = "#%06X".format(preset and RGB_MASK) }
                        )
                    }
                }
                LabeledSlider(R.string.color_hue, hue / HUE_MAX) { hue = it * HUE_MAX }
                LabeledSlider(R.string.color_saturation, saturation) { saturation = it }
                LabeledSlider(R.string.color_brightness, brightness) { brightness = it }
            }
        },
    )
}

@Composable
private fun LabeledSlider(labelRes: Int, value: Float, onChange: (Float) -> Unit) {
    Column {
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp),
        )
        Slider(value = value, onValueChange = onChange, modifier = Modifier.fillMaxWidth())
    }
}

/** Picks one of a few [colors], like the app icon's: a grid of round swatches, [selected] marked. */
@OptIn(ExperimentalLayoutApi::class)
fun Activity.showSwatchPicker(title: String, colors: List<Int>, selected: Int, onPick: (Int) -> Unit) {
    showComposeDialog { dismiss ->
        AlertDialog(
            onDismissRequest = dismiss,
            confirmButton = { DialogButton(stringResource(org.fossify.commons.R.string.cancel), dismiss) },
            title = { Text(title) },
            text = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    colors.forEach { color ->
                        val ring = if (color == selected) MaterialTheme.colorScheme.onSurface else Color.Transparent
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .border(2.dp, ring, CircleShape)
                                .padding(3.dp)
                                .clip(CircleShape)
                                .background(Color(color))
                                .clickable(role = Role.Button) {
                                    dismiss()
                                    onPick(color)
                                }
                                .semantics { contentDescription = "#%06X".format(color and RGB_MASK) }
                        )
                    }
                }
            },
        )
    }
}
