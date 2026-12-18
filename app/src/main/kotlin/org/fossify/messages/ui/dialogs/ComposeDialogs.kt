package org.fossify.messages.ui.dialogs

import android.app.Activity
import androidx.activity.ComponentActivity
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import android.view.ViewGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import org.fossify.messages.ui.theme.MessagesTheme

private const val CHOICES_MAX_HEIGHT = 420
private const val TEXT_MAX_LINES = 6

/**
 * Shows [content] above the current screen, in the app's colors, until it calls the dismiss
 * function it is given. The dialog lives in a small view added to the screen and removed with it.
 */
fun Activity.showComposeDialog(content: @Composable (dismiss: () -> Unit) -> Unit) {
    val root = findViewById<ViewGroup>(android.R.id.content) ?: return
    // A screen that never set its own content has no owners for Compose yet: give it the activity's
    val decor = window.decorView
    if (this is ComponentActivity && decor.findViewTreeLifecycleOwner() == null) {
        decor.setViewTreeLifecycleOwner(this)
        decor.setViewTreeViewModelStoreOwner(this)
        decor.setViewTreeSavedStateRegistryOwner(this)
    }
    val host = ComposeView(this)
    val dismiss = { root.post { root.removeView(host) }; Unit }
    host.setContent { MessagesTheme { content(dismiss) } }
    root.addView(host, ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
}

/** A text button of a dialog. */
@Composable
fun DialogButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    TextButton(onClick = onClick, modifier = modifier) { Text(text) }
}

/** A question or a notice with one or two buttons; [cancelText] null shows a single button. */
@Composable
fun MessageDialog(
    message: String,
    confirmText: String,
    cancelText: String?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    title: String? = null,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { DialogButton(confirmText, onConfirm) },
        dismissButton = cancelText?.let { { DialogButton(it, onDismiss) } },
        title = title?.let { { Text(it) } },
        text = { Text(message) },
    )
}

/** One choice of a [ChoiceDialog]. */
class DialogChoice(val label: String, val selected: Boolean, val onPick: () -> Unit)

/** A list of choices, the current one marked: a tap picks it and closes the dialog. */
@Composable
fun ChoiceDialog(title: String?, choices: List<DialogChoice>, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { DialogButton(stringResource(org.fossify.commons.R.string.cancel), onDismiss) },
        title = title?.let { { Text(it) } },
        text = {
            Column(Modifier.heightIn(max = CHOICES_MAX_HEIGHT.dp).verticalScroll(rememberScrollState())) {
                choices.forEach { choice ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(selected = choice.selected, role = Role.RadioButton, onClick = choice.onPick)
                            .padding(vertical = 4.dp),
                    ) {
                        RadioButton(selected = choice.selected, onClick = null)
                        Text(choice.label, modifier = Modifier.padding(start = 16.dp))
                    }
                }
            }
        },
    )
}

/** What a [TextInputDialog] asks for. [deleteText] adds a button that removes the item edited. */
class TextInputSpec(
    val title: String?,
    val label: String,
    val initial: String = "",
    val placeholder: String? = null,
    val multiLine: Boolean = false,
    val deleteText: String? = null,
)

/**
 * A single text to type, the keyboard open. [onSave] gets the text and says whether the dialog
 * may close, so an empty name can be refused.
 */
@Composable
fun TextInputDialog(
    spec: TextInputSpec,
    onSave: (String) -> Boolean,
    onDismiss: () -> Unit,
    onDelete: () -> Unit = {},
) {
    var value by remember { mutableStateOf(TextFieldValue(spec.initial, TextRange(spec.initial.length))) }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        focus.requestFocus()
        keyboard?.show()
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            DialogButton(stringResource(org.fossify.commons.R.string.ok), { if (onSave(value.text)) onDismiss() })
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                spec.deleteText?.let { DialogButton(it, { onDismiss(); onDelete() }) }
                DialogButton(stringResource(org.fossify.commons.R.string.cancel), onDismiss)
            }
        },
        title = spec.title?.let { { Text(it) } },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text(spec.label) },
                placeholder = spec.placeholder?.let { { Text(it) } },
                singleLine = !spec.multiLine,
                maxLines = if (spec.multiLine) TEXT_MAX_LINES else 1,
                keyboardOptions = KeyboardOptions(
                    capitalization = if (spec.multiLine) {
                        KeyboardCapitalization.Sentences
                    } else {
                        KeyboardCapitalization.None
                    },
                ),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
        },
    )
}
