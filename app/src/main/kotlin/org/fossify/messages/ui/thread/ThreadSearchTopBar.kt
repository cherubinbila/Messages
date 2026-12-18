package org.fossify.messages.ui.thread

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import org.fossify.messages.R
import org.fossify.messages.activities.ThreadSearchBar

/**
 * The search of a conversation in place of its top bar, as one pill like the message bar: back,
 * the words, then where we are ("2/14") with the arrows to older and newer matches, or in red
 * that nothing was found, with a cross to clear the words.
 */
@Composable
fun ThreadSearchTopBar(search: ThreadSearchBar, modifier: Modifier = Modifier) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .height(52.dp),
    ) {
        SearchPillContent(search)
    }
}

@Composable
private fun SearchPillContent(search: ThreadSearchBar) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = search::close) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.close_search))
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (search.query.isEmpty()) {
                Text(
                    text = stringResource(R.string.search_in_conversation),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            BasicTextField(
                value = search.query,
                onValueChange = search::onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { search.searchNow() }),
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
            )
        }
        SearchState(search)
    }
}

/** Where we are and the arrows when something was found, else in red that nothing was, and a cross. */
@Composable
private fun SearchState(search: ThreadSearchBar) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        val result = search.resultText
        if (result != null) {
            Text(
                text = result,
                style = MaterialTheme.typography.labelLarge,
                color = if (search.hasHits) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.error
                },
                maxLines = 1,
                modifier = Modifier.padding(start = 8.dp, end = if (search.hasHits) 0.dp else 4.dp),
            )
        }
        if (search.hasHits) {
            IconButton(onClick = search::older, enabled = search.canGoOlder) {
                Icon(Icons.Filled.KeyboardArrowUp, stringResource(R.string.older_result))
            }
            IconButton(onClick = search::newer, enabled = search.canGoNewer) {
                Icon(Icons.Filled.KeyboardArrowDown, stringResource(R.string.newer_result))
            }
        } else if (search.query.isNotEmpty()) {
            IconButton(onClick = { search.onQueryChange("") }) {
                Icon(Icons.Filled.Close, stringResource(R.string.clear_search_text))
            }
        }
    }
}
