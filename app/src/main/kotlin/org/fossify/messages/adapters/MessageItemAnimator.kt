package org.fossify.messages.adapters

import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.RecyclerView

/**
 * New messages at the bottom of a conversation rise into place while fading in, instead of only
 * fading in. Older items, such as a whole conversation loading, keep the plain fade.
 */
class MessageItemAnimator : DefaultItemAnimator() {

    private val rising = HashSet<RecyclerView.ViewHolder>()

    override fun animateAdd(holder: RecyclerView.ViewHolder): Boolean {
        val itemCount = holder.bindingAdapter?.itemCount ?: return super.animateAdd(holder)
        if (holder.bindingAdapterPosition < itemCount - RISING_ITEMS) {
            return super.animateAdd(holder)
        }

        val view = holder.itemView
        view.animate().cancel()
        view.alpha = 0f
        view.translationY = RISE_DP * view.resources.displayMetrics.density
        rising.add(holder)
        dispatchAddStarting(holder)
        view.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(RISE_MILLIS)
            .setInterpolator(DecelerateInterpolator())
            .withEndAction { finishRise(holder) }
            .start()
        return false
    }

    private fun finishRise(holder: RecyclerView.ViewHolder) {
        if (rising.remove(holder)) {
            reset(holder.itemView)
            dispatchAddFinished(holder)
            if (!isRunning) {
                dispatchAnimationsFinished()
            }
        }
    }

    override fun endAnimation(item: RecyclerView.ViewHolder) {
        if (item in rising) {
            item.itemView.animate().cancel()
            finishRise(item)
        }
        super.endAnimation(item)
    }

    override fun endAnimations() {
        rising.toList().forEach {
            it.itemView.animate().cancel()
            finishRise(it)
        }
        super.endAnimations()
    }

    override fun isRunning() = rising.isNotEmpty() || super.isRunning()

    private fun reset(view: View) {
        view.alpha = 1f
        view.translationY = 0f
    }

    companion object {
        // The last items of the list: the messages just sent or received, with their status
        private const val RISING_ITEMS = 3
        private const val RISE_DP = 24f
        private const val RISE_MILLIS = 220L
    }
}
