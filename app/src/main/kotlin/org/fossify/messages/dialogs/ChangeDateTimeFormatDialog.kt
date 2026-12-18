package org.fossify.messages.dialogs

import android.app.Activity
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.fossify.commons.extensions.baseConfig
import org.fossify.commons.helpers.DATE_FORMAT_EIGHT
import org.fossify.commons.helpers.DATE_FORMAT_FIVE
import org.fossify.commons.helpers.DATE_FORMAT_FOUR
import org.fossify.commons.helpers.DATE_FORMAT_ONE
import org.fossify.commons.helpers.DATE_FORMAT_SEVEN
import org.fossify.commons.helpers.DATE_FORMAT_SIX
import org.fossify.commons.helpers.DATE_FORMAT_THREE
import org.fossify.commons.helpers.DATE_FORMAT_TWO
import org.fossify.messages.ui.dialogs.DialogButton
import org.fossify.messages.ui.dialogs.showComposeDialog
import java.util.Calendar

/**
 * Picks how dates are written, each format shown on the same sample day, and whether times use
 * 24 hours. [callback] runs once saved. Takes the place of the Fossify dialog of the same name.
 */
class ChangeDateTimeFormatDialog(private val activity: Activity, private val callback: () -> Unit) {
    // Properties, not locals of init: the Compose compiler loses locals of init captured in a nested lambda
    private val samples = FORMATS.map { it to formatSample(it) }
    private val initialFormat = activity.baseConfig.dateFormat.takeIf { it in FORMATS } ?: DATE_FORMAT_EIGHT

    init {
        activity.showComposeDialog { dismiss ->
            var format by remember { mutableStateOf(initialFormat) }
            var use24Hours by remember { mutableStateOf(activity.baseConfig.use24HourFormat) }
            AlertDialog(
                onDismissRequest = dismiss,
                confirmButton = {
                    DialogButton(activity.getString(org.fossify.commons.R.string.ok), {
                        activity.baseConfig.dateFormat = format
                        activity.baseConfig.use24HourFormat = use24Hours
                        dismiss()
                        callback()
                    })
                },
                dismissButton = { DialogButton(activity.getString(org.fossify.commons.R.string.cancel), dismiss) },
                title = { Text(activity.getString(org.fossify.commons.R.string.change_date_and_time_format)) },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        samples.forEach { (value, sample) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .selectable(value == format, role = Role.RadioButton) { format = value }
                                    .padding(vertical = 4.dp),
                            ) {
                                RadioButton(selected = value == format, onClick = null)
                                Text(sample, modifier = Modifier.padding(start = 16.dp))
                            }
                        }
                        HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .toggleable(use24Hours, role = Role.Switch) { use24Hours = it }
                                .padding(vertical = 4.dp),
                        ) {
                            Text(
                                activity.getString(org.fossify.commons.R.string.use_24_hour_time_format),
                                modifier = Modifier.weight(1f),
                            )
                            Switch(checked = use24Hours, onCheckedChange = null)
                        }
                    }
                },
            )
        }
    }

    private fun formatSample(format: String): String {
        val calendar = Calendar.getInstance().apply { timeInMillis = SAMPLE_DAY }
        return DateFormat.format(format, calendar).toString()
    }

    companion object {
        private const val SAMPLE_DAY = 1676419200000L // February 15, 2023
        private val FORMATS = listOf(
            DATE_FORMAT_ONE, DATE_FORMAT_TWO, DATE_FORMAT_THREE, DATE_FORMAT_FOUR,
            DATE_FORMAT_FIVE, DATE_FORMAT_SIX, DATE_FORMAT_SEVEN, DATE_FORMAT_EIGHT,
        )
    }
}
