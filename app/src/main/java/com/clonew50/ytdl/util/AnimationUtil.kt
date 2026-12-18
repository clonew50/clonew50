package com.clonew50.ytdl.util

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.Animation
import android.view.animation.AnimationUtils
import android.view.animation.DecelerateInterpolator
import android.view.animation.LayoutAnimationController
import android.view.animation.OvershootInterpolator
import androidx.core.view.isVisible
import androidx.interpolator.view.animation.FastOutSlowInInterpolator
import androidx.recyclerview.widget.RecyclerView
import com.clonew50.ytdl.R

/**
 * Central animation helpers used to make the whole app feel alive:
 * - press feedback on every clickable view (scale down on touch, spring back on release)
 * - staggered "build-in" of a screen's elements when it opens
 * - pop-in for floating buttons
 * - one-shot cascade for RecyclerView lists
 *
 * Every animation runs through its own AnimatorSet / property, so one animation never
 * cancels another one on the same view and no view is left half-transparent, shifted
 * or scaled down when a screen is closed early or a row gets recycled.
 */
object AnimationUtil {

    private const val PRESS_SCALE = 0.95f
    private const val PRESS_DURATION = 90L
    private const val RELEASE_DURATION = 160L
    private const val BUILD_IN_RISE_DP = 24f
    private const val LIST_CASCADE_DELAY_FRACTION = 0.08f
    private const val LIST_CASCADE_MAX_DELAY_MS = 360L
    private const val MAX_STAGGER_TOTAL_DELAY_MS = 540L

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
        "EditText",
        "TextInputEditText",
        "SearchAutoComplete",
        "BetterVideoPlayer",
        "YouTubePlayerView",
        "WebView"
    )

    /** Complex widgets that should animate as one block instead of exploding into children. */
    private val blockLevelContainers = setOf(
        "RecyclerView",
        "ScrollView",
        "NestedScrollView",
        "HorizontalScrollView",
        "ViewPager2",
        "ShimmerFrameLayout",
        "MaterialToolbar",
        "Toolbar",
        "SearchBar",
        "SearchView",
        "NavigationBarView",
        "BottomNavigationView",
        "NavigationRailView",
        "NavigationView",
        "TabLayout",
        "MaterialCardView",
        "CardView",
        "FloatingActionButton",
        "ExtendedFloatingActionButton",
        "SmartisanTitleBar"
    )

    /**
     * Attaches spring press feedback to a single view with a click listener.
     * The listener always returns false so existing click and touch behaviour is untouched.
     */
    fun applyPressAnimation(view: View) {
        if (!isPressAnimatable(view)) return
        if (view.getTag(R.id.press_anim_attached) != null) return
        val pressAnimator = PressAnimator(view)
        view.setTag(R.id.press_anim_attached, pressAnimator)
        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> pressAnimator.animateTo(PRESS_SCALE, PRESS_DURATION)
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> pressAnimator.animateTo(1f, RELEASE_DURATION)
            }
            false
        }
        view.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) = pressAnimator.reset()
            override fun onViewDetachedFromWindow(v: View) = pressAnimator.reset()
        })
    }

    /** True when the view should receive press feedback. */
    private fun isPressAnimatable(view: View): Boolean {
        if (!view.isClickable || !view.isEnabled) return false
        if (!view.hasOnClickListeners()) return false
        val name = view.javaClass.simpleName
        return pressAnimationBlacklist.none { name.contains(it, ignoreCase = true) }
    }

    /**
     * Keeps press feedback isolated in its own AnimatorSet. It never calls
     * [View.animate] on the whole view, so it cannot cancel a build-in or pop-in
     * animation that is still running on another property.
     */
    private class PressAnimator(private val view: View) {
        private var current: AnimatorSet? = null

        fun animateTo(targetScale: Float, duration: Long) {
            current?.cancel()
            current = null
            val scaleX = ObjectAnimator.ofFloat(view, View.SCALE_X, view.scaleX, targetScale)
            val scaleY = ObjectAnimator.ofFloat(view, View.SCALE_Y, view.scaleY, targetScale)
            val set = AnimatorSet()
            set.playTogether(scaleX, scaleY)
            set.duration = duration
            set.interpolator = FastOutSlowInInterpolator()
            set.addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (current === animation) {
                        current = null
                        view.scaleX = targetScale
                        view.scaleY = targetScale
                    }
                }
            })
            current = set
            set.start()
        }

        fun reset() {
            current?.cancel()
            current = null
            view.scaleX = 1f
            view.scaleY = 1f
        }
    }

    /**
     * Walks the whole view tree and attaches press feedback to every clickable view.
     * RecyclerView children are skipped here, adapters call [applyPressAnimation] on their item views.
     */
    fun applyPressAnimations(root: View) {
        if (root is ViewGroup) {
            if (root !is RecyclerView) {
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
     *
     * Only one animator is placed per element. A plain container is flattened into its
     * visible children instead of animating parent and child at the same time, which is
     * what used to double the translation, square the alpha and leave elements stuck.
     */
    fun staggerChildrenIn(root: View?, baseDelayMs: Long = 0L, staggerMs: Long = 45L, durationMs: Long = 380L) {
        root ?: return
        val targets = mutableListOf<View>()
        if (root is ViewGroup) {
            for (i in 0 until root.childCount) {
                collectStaggerTargets(root.getChildAt(i), targets, 0)
                if (targets.size >= 32) break
            }
        } else if (root.isVisible) {
            targets.add(root)
        }
        if (targets.isEmpty()) return
        val cappedStagger = if (targets.size > 1) {
            minOf(staggerMs, MAX_STAGGER_TOTAL_DELAY_MS / (targets.size - 1))
        } else {
            staggerMs
        }
        targets.forEachIndexed { index, view ->
            animateIn(view, baseDelayMs + index * cappedStagger, durationMs)
        }
    }

    /**
     * Collects visible elements. Transparent, non-clickable layout containers are
     * unwrapped so the real controls (toolbar, search bar, cards, FABs...) are what
     * animates; everything else is treated as one block.
     */
    private fun collectStaggerTargets(view: View, out: MutableList<View>, depth: Int) {
        if (!view.isVisible) return
        if (out.size >= 32) return
        // FABs have their own overshoot pop-in, never fade/rise them twice
        if (view.javaClass.simpleName.contains("FloatingActionButton", ignoreCase = true)) return
        if (view is ViewGroup && depth < 5 && shouldAnimateChildren(view)) {
            val before = out.size
            for (i in 0 until view.childCount) {
                val child = view.getChildAt(i)
                if (child.isVisible) collectStaggerTargets(child, out, depth + 1)
                if (out.size >= 32) break
            }
            if (out.size > before) return
        }
        out.add(view)
    }

    private fun shouldAnimateChildren(group: ViewGroup): Boolean {
        if (group.isClickable || group.hasOnClickListeners()) return false
        if (group.background != null) return false
        if (group.elevation > 0f) return false
        val name = group.javaClass.simpleName
        if (blockLevelContainers.any { name.contains(it, ignoreCase = true) }) return false
        // don't spend entrance animation on internal player / ad / map surfaces
        if (name.contains("Player", true) || name.contains("WebView", true)) return false
        return true
    }

    /** Single view fade + rise. Cancellation always snaps the view to its final state. */
    fun animateIn(view: View, delayMs: Long = 0L, durationMs: Long = 380L) {
        if (view.getTag(R.id.build_in_animated) != null) return
        val density = view.resources.displayMetrics.density
        val rise = BUILD_IN_RISE_DP * density
        view.alpha = 0f
        view.translationY = rise
        val alpha = ObjectAnimator.ofFloat(view, View.ALPHA, 0f, 1f)
        val translation = ObjectAnimator.ofFloat(view, View.TRANSLATION_Y, rise, 0f)
        val set = AnimatorSet()
        set.playTogether(alpha, translation)
        set.duration = durationMs.coerceAtLeast(1L)
        set.startDelay = delayMs.coerceAtLeast(0L)
        set.interpolator = FastOutSlowInInterpolator()
        view.setTag(R.id.build_in_animated, set)
        set.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                view.alpha = 1f
                view.translationY = 0f
                if (view.getTag(R.id.build_in_animated) === animation) {
                    view.setTag(R.id.build_in_animated, true)
                }
            }
        })
        view.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewDetachedFromWindow(v: View) {
                if (v.getTag(R.id.build_in_animated) === set) set.cancel()
            }

            override fun onViewAttachedToWindow(v: View) = Unit
        })
        set.start()
    }

    /** Fade + rise for a whole subtree, used when the element itself can be split. */
    fun animateInDeep(view: View?, delayMs: Long = 0L) {
        staggerChildrenIn(view, delayMs)
    }

    /**
     * Overshoot scale-in, used for floating action buttons. Runs as a property
     * animation and snaps to fully visible when it ends or is cancelled.
     */
    fun popIn(view: View?, delayMs: Long = 120L) {
        view ?: return
        if (view.visibility != View.VISIBLE) return
        val previous = view.getTag(R.id.pop_in_animated) as? AnimatorSet
        previous?.cancel()

        view.alpha = 0f
        view.scaleX = 0f
        view.scaleY = 0f

        val scaleX = ObjectAnimator.ofFloat(view, View.SCALE_X, 0f, 1f).setDuration(380L)
        val scaleY = ObjectAnimator.ofFloat(view, View.SCALE_Y, 0f, 1f).setDuration(380L)
        val alpha = ObjectAnimator.ofFloat(view, View.ALPHA, 0f, 1f).setDuration(240L)
        scaleX.interpolator = OvershootInterpolator()
        scaleY.interpolator = OvershootInterpolator()
        alpha.interpolator = DecelerateInterpolator()

        val set = AnimatorSet()
        set.playTogether(scaleX, scaleY, alpha)
        set.startDelay = delayMs.coerceAtLeast(0L)
        view.setTag(R.id.pop_in_animated, set)
        set.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                if (view.getTag(R.id.pop_in_animated) === animation) {
                    view.setTag(R.id.pop_in_animated, null)
                    view.alpha = 1f
                    view.scaleX = 1f
                    view.scaleY = 1f
                }
            }
        })
        set.start()
    }

    /**
     * Pops the view in the first time it actually becomes visible and laid out.
     * Home's FABs start as GONE, so calling [popIn] in onViewCreated used to be skipped.
     */
    fun popInWhenVisible(view: View?, delayMs: Long = 120L) {
        view ?: return
        if (view.visibility == View.VISIBLE && view.width > 0 && view.height > 0) {
            popIn(view, delayMs)
            return
        }
        view.addOnLayoutChangeListener(object : View.OnLayoutChangeListener {
            override fun onLayoutChange(
                v: View, left: Int, top: Int, right: Int, bottom: Int,
                oldLeft: Int, oldTop: Int, oldRight: Int, oldBottom: Int
            ) {
                if (v.visibility == View.VISIBLE && v.width > 0 && v.height > 0) {
                    v.removeOnLayoutChangeListener(this)
                    popIn(v, delayMs)
                }
            }
        })
    }

    /**
     * Runs the list cascade exactly once when the first rows arrive, then removes the
     * LayoutAnimation from the RecyclerView. Keeping layoutAnimation in XML made every
     * later row added by Paging/scrolling fall in with a random delay, which is what
     * looked like rows hanging or getting skipped.
     */
    fun installListEntrance(recyclerView: RecyclerView?) {
        recyclerView ?: return
        if (recyclerView.getTag(R.id.list_entrance_installed) != null) return
        recyclerView.setTag(R.id.list_entrance_installed, true)
        // clear any XML layoutAnimation, the one-shot controller below replaces it
        recyclerView.layoutAnimation = null

        var played = false
        var scheduled = false
        var boundAdapter: RecyclerView.Adapter<*>? = null
        var observer: RecyclerView.AdapterDataObserver? = null

        fun trigger() {
            val adapter = recyclerView.adapter ?: return
            if (played || scheduled || adapter.itemCount == 0) return
            scheduled = true
            recyclerView.post {
                scheduled = false
                if (played) return@post
                val currentAdapter = recyclerView.adapter ?: return@post
                if (currentAdapter.itemCount == 0) return@post
                val controller = CappedCascadeController(
                    AnimationUtils.loadAnimation(recyclerView.context, R.anim.fall_down),
                    LIST_CASCADE_MAX_DELAY_MS
                )
                controller.delay = LIST_CASCADE_DELAY_FRACTION
                controller.order = LayoutAnimationController.ORDER_NORMAL
                played = true
                recyclerView.layoutAnimation = controller
                recyclerView.scheduleLayoutAnimation()
                // Animations are assigned during the next layout pass; after that the
                // controller is no longer needed and must not affect later rows.
                recyclerView.postDelayed({
                    if (recyclerView.layoutAnimation === controller) {
                        recyclerView.layoutAnimation = null
                    }
                }, 900L)
            }
        }

        val dataObserver = object : RecyclerView.AdapterDataObserver() {
            override fun onChanged() = trigger()
            override fun onItemRangeInserted(positionStart: Int, itemCount: Int) = trigger()
            override fun onItemRangeChanged(positionStart: Int, itemCount: Int) = trigger()
            override fun onItemRangeChanged(positionStart: Int, itemCount: Int, payload: Any?) = trigger()
        }

        fun unbindAdapter() {
            observer?.let { obs -> boundAdapter?.unregisterAdapterDataObserver(obs) }
            observer = null
            boundAdapter = null
        }

        fun bindAdapter() {
            val adapter = recyclerView.adapter
            if (adapter === boundAdapter) return
            unbindAdapter()
            if (adapter != null) {
                boundAdapter = adapter
                observer = dataObserver
                adapter.registerAdapterDataObserver(dataObserver)
            }
            trigger()
        }

        recyclerView.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) = bindAdapter()
            override fun onViewDetachedFromWindow(v: View) = unbindAdapter()
        })
        if (recyclerView.isAttachedToWindow) {
            bindAdapter()
        } else {
            recyclerView.post { if (recyclerView.isAttachedToWindow) bindAdapter() }
        }
    }

    /** Sequential cascade whose per-row delay is capped so long lists never wait seconds. */
    private class CappedCascadeController(
        animation: Animation,
        private val maxDelayMs: Long
    ) : LayoutAnimationController(animation) {
        override fun getDelayForView(view: View): Long {
            return super.getDelayForView(view).coerceIn(0L, maxDelayMs)
        }
    }

    /** Runs [block] after the view has been laid out, so children exist already. */
    fun withLaidOutChildren(view: View?, block: () -> Unit) {
        if (view == null) return
        if (view.width > 0 && view.height > 0) block()
        else view.post(block)
    }
}
