package org.fossify.messages.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.request.RequestOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.fossify.commons.helpers.SimpleContactsHelper
import org.fossify.messages.helpers.getLetterAvatar

/**
 * A contact's round photo, or while it loads and when there is none, their initials on a soft
 * tone (a group icon for a group).
 */
@Composable
fun Avatar(
    name: String,
    photoUri: String?,
    isGroup: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
) {
    val context = LocalContext.current
    val sizePx = with(LocalDensity.current) { size.roundToPx() }
    val placeholder = remember(name, isGroup, sizePx) {
        val drawable = if (isGroup) {
            SimpleContactsHelper(context).getColoredGroupIcon(name)
        } else {
            context.getLetterAvatar(name)
        }
        drawable.toBitmap(sizePx, sizePx).asImageBitmap()
    }
    var photo by remember(photoUri) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(photoUri, sizePx) {
        if (!photoUri.isNullOrEmpty()) {
            photo = withContext(Dispatchers.IO) {
                runCatching {
                    Glide.with(context.applicationContext)
                        .asBitmap()
                        .load(photoUri)
                        .apply(RequestOptions().diskCacheStrategy(DiskCacheStrategy.RESOURCE).circleCrop())
                        .submit(sizePx, sizePx)
                        .get()
                        .asImageBitmap()
                }.getOrNull()
            }
        }
    }
    Image(
        bitmap = photo ?: placeholder,
        contentDescription = null,
        modifier = modifier.size(size).clip(CircleShape),
    )
}
