package com.clonew50.ytdl.util

import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import androidx.core.view.isVisible
import androidx.interpolator.view.animation.FastOutSlowInInterpolator
import com.clonew50.ytdl.R

/**
 * Central animation helpers used to make the whole app feel alive:
 * - press feedback on every clickable view (scale down on touch, spring back on release)
 * - staggered "build-in" of a screen's elements when it opens
 * - pop-in for floating buttons
 *
 * All entry points are idempotent per view, so calling them again on the same
 * view hierarchy is a no-op.
 */
object AnimationUtil {

    private const val PRESS_SCALE = 0.95f
    private const val PRESS_DURATION = 90L
    private const val RELEASE_DURATION = 160L

    /** Views that handle their own touch gestures never get press feedback. */
    private val pressAnimationBlacklist = setOf(
        "RecyclerView",
        "NestedScrollView",
        "HorizontalScrollView",
        "ScrollView",
        "ViewPager2",
        "Slider",
        "SeekBar",
        "Switch",
        "SwitchCompat",
        "MaterialSwitch",
        "BetterVideoPlayer",
        "YouTubePlayerView"
    )

    /**
     * Attaches spring press feedback to a single view with a click listener.
     * The listener always returns false so existing click and touch behaviour is untouched.
     */
    fun applyPressAnimation(view: View) {
        if (!isPressAnimatable(view)) return
        if (view.getTag(R.id.press_anim_attached) != null) return
        view.setTag(R.id.press_anim_attached, true)
        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    v.animate().cancel()
                    v.animate()
                        .scaleX(PRESS_SCALE)
                        .scaleY(PRESS_SCALE)
                        .setDuration(PRESS_DURATION)
                        .setInterpolator(FastOutSlowInInterpolator())
                        .start()
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.animate().cancel()
                    v.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(RELEASE_DURATION)
                        .setInterpolator(FastOutSlowInInterpolator())
                        .start()
                }
            }
            false
        }
    }

    /** True when the view should receive press feedback. */
    private fun isPressAnimatable(view: View): Boolean {
        if (!view.isClickable || !view.isEnabled) return false
        if (!view.hasOnClickListeners()) return false
        val name = view.javaClass.simpleName
        return pressAnimationBlacklist.none { name.contains(it, ignoreCase = true) }
    }

    /**
     * Walks the whole view tree and attaches press feedback to every clickable view.
     * RecyclerView children are skipped here, adapters call [applyPressAnimation] on their item views.
     */
    fun applyPressAnimations(root: View) {
        if (root is ViewGroup) {
            if (root !is androidx.recyclerview.widget.RecyclerView) {
                for (i in 0 until root.childCount) {
                    applyPressAnimations(root.getChildAt(i))
                }
            }
        }
        applyPressAnimation(root)
    }

    /**
     * The app open animation: every top-level element of the screen fades and slides into
     * place one after another, so the UI visibly builds itself element by element.
     */
    fun staggerChildrenIn(root: View?, baseDelayMs: Long = 0L, staggerMs: Long = 45L, durationMs: Long = 380L) {
        root ?: return
        val children = collectStaggerTargets(root)
        children.forEachIndexed { index, view ->
            animateIn(view, baseDelayMs + index * staggerMs, durationMs)
        }
    }

    /**
     * Collects the views that take part in the staggered build-in: the direct children of the
     * root and, one level deeper, the children of plain containers (not scrollable lists),
     * so a screen with a toolbar, a column of buttons and a floating button animates as
     * separate elements instead of one block.
     */
    private fun collectStaggerTargets(root: View): List<View> {
        val targets = mutableListOf<View>()
        val rootGroup = root as? ViewGroup ?: return listOf(root).filter { it.isVisible }
        if (rootGroup !is androidx.recyclerview.widget.RecyclerView) {
            for (i in 0 until rootGroup.childCount) {
                val child = rootGroup.getChildAt(i)
                if (!child.isVisible) continue
                targets.add(child)
                val group = child as? ViewGroup ?: continue
                if (group is androidx.recyclerview.widget.RecyclerView) continue
                if (group is android.widget.ScrollView || group is androidx.core.widget.NestedScrollView) continue
                for (j in 0 until group.childCount) {
                    val inner = group.getChildAt(j)
                    if (inner.isVisible) targets.add(inner)
                }
            }
        }
        return targets
    }

    /** Single view fade + rise. */
    fun animateIn(view: View, delayMs: Long = 0L, durationMs: Long = 380L) {
        if (view.getTag(R.id.build_in_animated) != null) return
        view.setTag(R.id.build_in_animated, true)
        view.alpha = 0f
        view.translationY = (24 * view.resources.displayMetrics.density)
        view.animate()
            .alpha(1f)
            .translationY(0f)
            .setStartDelay(delayMs)
            .setDuration(durationMs)
            .setInterpolator(androidx.interpolator.view.animation.FastOutSlowInInterpolator())
            .start()
    }

    /** Fade + rise for a whole subtree, used when the element itself can be split. */
    fun animateInDeep(view: View?, delayMs: Long = 0L) {
        staggerChildrenIn(view, delayMs)
    }

    /** Overshoot scale-in, used for floating action buttons. */
    fun popIn(view: View?, delayMs: Long = 120L) {
        view ?: return
        if (view.visibility != View.VISIBLE) return
        val pop = AnimationUtils.loadAnimation(view.context, R.anim.pop_in)
        pop.startOffset = delayMs
        view.startAnimation(pop)
    }

    /** Runs [block] after the view has been laid out, so children exist already. */
    fun withLaidOutChildren(view: View?, block: () -> Unit) {
        if (view == null) return
        if (view.width > 0 && view.height > 0) block()
        else view.post(block)
    }
}