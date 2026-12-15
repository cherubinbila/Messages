package org.fossify.messages.ui

import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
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
import androidx.compose.ui.graphics.asAndroidBitmap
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
import java.util.concurrent.CancellationException
import java.util.concurrent.ExecutionException
import kotlinx.coroutines.withContext
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.helpers.SimpleContactsHelper
import org.fossify.messages.helpers.getLetterAvatar

/**
 * A contact's round photo, or while it loads and when there is none, their initials on a soft
 * tone (a group icon for a group). Both are kept in [AvatarCache], so scrolling back to a row
 * draws it at once without loading or drawing it again. A photo carried in a contact card comes
 * as [photoData] instead of an address.
 */
@Composable
fun Avatar(
    name: String,
    photoUri: String?,
    isGroup: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    photoData: ByteArray? = null,
) {
    val context = LocalContext.current
    val sizePx = with(LocalDensity.current) { size.roundToPx() }
    // Keyed on the page color too: the initials' tones follow the theme, and must change with it
    val pageColor = context.getProperBackgroundColor()
    val placeholder = remember(name, isGroup, sizePx, pageColor) {
        AvatarCache.placeholder(context, name, isGroup, sizePx)
    }
    val model: Any? = photoData ?: photoUri?.takeIf { it.isNotEmpty() }
    val photoKey = when (model) {
        is ByteArray -> "data|${model.contentHashCode()}|$sizePx"
        null -> null
        else -> "photo|$model|$sizePx"
    }
    var photo by remember(photoKey) { mutableStateOf(photoKey?.let(AvatarCache::get)) }
    LaunchedEffect(photoKey) {
        if (photoKey != null && photo == null) {
            photo = withContext(Dispatchers.IO) { AvatarCache.loadPhoto(context, model, sizePx, photoKey) }
        }
    }
    Image(
        bitmap = photo ?: placeholder,
        contentDescription = null,
        modifier = modifier.size(size).clip(CircleShape),
    )
}

/** The avatars drawn lately, within a small share of the app's memory; the oldest go first. */
object AvatarCache {
    private const val MEMORY_SHARE = 16
    private val maxBytes = (Runtime.getRuntime().maxMemory() / MEMORY_SHARE).toInt()
    private val cache = object : LruCache<String, ImageBitmap>(maxBytes) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.asAndroidBitmap().byteCount
    }

    fun get(key: String): ImageBitmap? = cache.get(key)

    fun placeholder(context: Context, name: String, isGroup: Boolean, sizePx: Int): ImageBitmap {
        // The tones follow the theme, so a theme change draws them again
        val key = "initials|$isGroup|$name|$sizePx|${context.getProperBackgroundColor()}"
        return cache.get(key) ?: run {
            val drawable = if (isGroup) {
                SimpleContactsHelper(context).getColoredGroupIcon(name)
            } else {
                context.getLetterAvatar(name)
            }
            drawable.toBitmap(sizePx, sizePx).asImageBitmap().also { cache.put(key, it) }
        }
    }

    /**
     * Loads the photo at [model] (an address or the picture's bytes), round unless not [round],
     * then cut square. Glide's own bitmap
     * goes back to Glide right away: only a copy is kept, so no load stays open.
     */
    fun loadPhoto(context: Context, model: Any?, sizePx: Int, key: String, round: Boolean = true): ImageBitmap? {
        val glide = Glide.with(context.applicationContext)
        val options = RequestOptions().diskCacheStrategy(DiskCacheStrategy.RESOURCE)
        val target = glide.asBitmap()
            .load(model)
            .apply(if (round) options.circleCrop() else options.centerCrop())
            .submit(sizePx, sizePx)
        return try {
            val bitmap = target.get()
            bitmap.copy(bitmap.config ?: Bitmap.Config.ARGB_8888, false).asImageBitmap().also { cache.put(key, it) }
        } catch (ignored: ExecutionException) {
            null
        } catch (ignored: CancellationException) {
            null
        } catch (ignored: InterruptedException) {
            null
        } finally {
            glide.clear(target)
        }
    }

    /** Frees everything, when the system runs short of memory. */
    fun clear() = cache.evictAll()
}
