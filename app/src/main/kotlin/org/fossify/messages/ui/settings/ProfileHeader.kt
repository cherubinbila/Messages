package org.fossify.messages.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.fossify.messages.ui.Avatar

/**
 * A person or a conversation at the top of a page: a big round photo, the name, with a pencil when
 * [onEditName] lets it be changed, and a [subtitle] under it.
 */
@Composable
fun ProfileHeader(
    name: String,
    photoUri: String?,
    isGroup: Boolean,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    editLabel: String? = null,
    onEditName: (() -> Unit)? = null,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth().padding(vertical = 8.dp),
    ) {
        Avatar(name, photoUri, isGroup, size = 96.dp)
        Spacer(Modifier.height(12.dp))
        val nameModifier = if (onEditName != null) {
            Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClickLabel = editLabel, onClick = onEditName)
        } else {
            Modifier
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = nameModifier.padding(horizontal = 8.dp)) {
            Text(name, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            if (onEditName != null) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    Icons.Outlined.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        subtitle?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}
