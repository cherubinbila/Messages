package org.fossify.messages.activities

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ImageSpan
import android.util.TypedValue
import androidx.core.graphics.drawable.toBitmap
import androidx.core.graphics.drawable.toDrawable
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.request.RequestOptions
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.transition.Transition
import com.google.android.material.appbar.MaterialToolbar
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.helpers.SimpleContactsHelper
import org.fossify.messages.R
import org.fossify.messages.helpers.SimBadgeDrawable
import org.fossify.messages.helpers.getLetterAvatar

/**
 * The top of a conversation: the contact's photo or initial, the name, and under it the SIM used
 * (its drawing with the number) and its operator, or the phone number with a single SIM.
 */
class ThreadHeader(private val activity: Activity, private val toolbar: MaterialToolbar) {

    private val avatarSize = activity.resources.getDimensionPixelSize(R.dimen.thread_header_avatar_size)
    private var shownPhoto: String? = null
    private var shownTitle: String? = null

    fun bindTitle(title: String, photoUri: String?, isGroup: Boolean) {
        toolbar.title = title
        if (title == shownTitle && photoUri == shownPhoto) {
            return
        }
        shownTitle = title
        shownPhoto = photoUri

        val helper = SimpleContactsHelper(activity)
        val placeholder: Drawable = if (isGroup) {
            helper.getColoredGroupIcon(title)
        } else {
            activity.getLetterAvatar(title)
        }
        setAvatar(placeholder)
        if (photoUri.isNullOrEmpty() || activity.isDestroyed) {
            return
        }

        Glide.with(activity)
            .asBitmap()
            .load(photoUri)
            .apply(RequestOptions().diskCacheStrategy(DiskCacheStrategy.RESOURCE).circleCrop())
            .into(object : CustomTarget<Bitmap>(avatarSize, avatarSize) {
                override fun onResourceReady(resource: Bitmap, transition: Transition<in Bitmap>?) {
                    setAvatar(resource.toDrawable(activity.resources))
                }

                override fun onLoadCleared(placeholder: Drawable?) = Unit
            })
    }

    /** Shows [simNumber] (its drawing) and [operator]; with no SIM to show, [fallback] alone. */
    fun bindSubtitle(simNumber: Int?, operator: String?, fallback: String?) {
        if (simNumber == null) {
            toolbar.subtitle = fallback
            return
        }

        val text = SpannableStringBuilder("  ").append(operator.orEmpty())
        val badgeHeight = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP, SUBTITLE_SIM_HEIGHT_SP, toolbar.resources.displayMetrics
        ).toInt()
        val badge = SimBadgeDrawable(activity, simNumber.toString(), activity.getProperTextColor()).apply {
            val width = intrinsicWidth * badgeHeight / intrinsicHeight.coerceAtLeast(1)
            setBounds(0, 0, width, badgeHeight)
        }
        text.setSpan(ImageSpan(badge, ImageSpan.ALIGN_BOTTOM), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        toolbar.subtitle = text
    }

    // The toolbar shows its logo at the drawable's own size
    private fun setAvatar(drawable: Drawable) {
        toolbar.logo = drawable.toBitmap(avatarSize, avatarSize).toDrawable(activity.resources)
    }

    companion object {
        private const val SUBTITLE_SIM_HEIGHT_SP = 13f
    }
}
