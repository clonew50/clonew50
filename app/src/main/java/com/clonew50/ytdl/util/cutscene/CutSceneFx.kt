package com.clonew50.ytdl.util.cutscene

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.os.Build
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import java.util.concurrent.atomic.AtomicInteger

/**
 * One frame of a cut scene. [durationMs] is the scene length, [delayMs] an
 * optional wait before it starts (used to sequence multi-stage scenes).
 */
open class CutSceneEffect(
    val durationMs: Long,
    val delayMs: Long = 0L,
    val cinematic: Boolean = true
) {
    internal var startAt = 0L
    internal var done = false

    /** [progress] is 0..1 over the effect timeline. */
    open fun draw(canvas: Canvas, progress: Float) {}

    /** Called once when the whole timeline finished. */
    open fun onDone() {}
}

/**
 * Non-interactive full-window canvas that plays cut scenes over the real UI.
 * It never consumes touches and detaches itself as soon as the queue drains.
 */
internal class CutSceneOverlay(context: Context) : View(context) {

    private val effects = ArrayList<CutSceneEffect>()
    private var animating = false
    private var detached = false

    private val frame = object : Runnable {
        override fun run() {
            if (detached) return
            val now = SystemClock.uptimeMillis()
            invalidate()
            var alive = false
            for (e in effects) {
                if (now < e.startAt + e.durationMs) {
                    alive = true
                    break
                }
            }
            if (alive) postOnAnimation(this) else finishUp()
        }
    }

    init {
        setWillNotDraw(false)
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            elevation = 0f
        }
        alpha = 1f
    }

    fun enqueue(effect: CutSceneEffect, delayMs: Long = effect.delayMs) {
        if (detached) return
        effect.startAt = SystemClock.uptimeMillis() + delayMs.coerceAtLeast(0L)
        effects.add(effect)
        if (!animating) {
            animating = true
            postOnAnimation(frame)
        }
    }

    override fun onTouchEvent(event: android.view.MotionEvent?): Boolean = false

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val now = SystemClock.uptimeMillis()
        val it = effects.iterator()
        while (it.hasNext()) {
            val e = it.next()
            val total = e.startAt + e.durationMs
            if (now < e.startAt) continue
            val p = ((now - e.startAt).toFloat() / e.durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
            if (p >= 1f) {
                if (!e.done) {
                    e.done = true
                    runCatching { e.onDone() }
                }
                it.remove()
            } else {
                runCatching { e.draw(canvas, p) }
            }
        }
        if (effects.isEmpty()) finishUp()
    }

    private fun finishUp() {
        if (detached) return
        animating = false
        if (effects.isNotEmpty()) {
            postOnAnimation(frame)
            return
        }
        detached = true
        removeCallbacks(frame)
        (parent as? ViewGroup)?.removeView(this)
    }
}

/** Entry point for all cut scenes. Variant counters ensure consecutive calls never repeat a scene. */
object CutSceneFx {

    private val snatchCounter = AtomicInteger()
    private val areaSnatchCounter = AtomicInteger()
    private val sliceCounter = AtomicInteger()
    private val celebrateCounter = AtomicInteger()
    private val pauseCounter = AtomicInteger()
    private val resumeCounter = AtomicInteger()
    private val copyCounter = AtomicInteger()

    class Snapshot(
        val bitmap: Bitmap?,
        val x: Float,
        val y: Float,
        val width: Float,
        val height: Float
    ) {
        val cx: Float get() = x + width / 2f
        val cy: Float get() = y + height / 2f

        fun recycle() {
            runCatching { bitmap?.recycle() }
        }
    }

    private fun next(counter: AtomicInteger, size: Int): Int =
        Math.floorMod(counter.getAndIncrement(), size)

    private fun rootOf(activity: Activity?, windowRoot: ViewGroup?): ViewGroup? {
        if (windowRoot != null) return windowRoot
        val act = activity ?: return null
        if (act.isFinishing || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1 && act.isDestroyed)) return null
        return act.window?.decorView as? ViewGroup
    }

    private fun overlayOf(root: ViewGroup?): CutSceneOverlay? {
        val decor = root ?: return null
        for (i in 0 until decor.childCount) {
            val c = decor.getChildAt(i)
            if (c is CutSceneOverlay) return c
        }
        val ov = CutSceneOverlay(decor.context)
        val lp = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        decor.addView(ov, lp)
        return ov
    }

    private fun overlayOf(activity: Activity?): CutSceneOverlay? = overlayOf(rootOf(activity, null))

    /** Finds a child whose tag equals [tag], used to locate the card currently showing an item. */
    fun findByTag(root: View?, tag: String): View? {
        val v = root ?: return null
        if (v.tag == tag) return v
        if (v is ViewGroup) {
            for (i in 0 until v.childCount) {
                findByTag(v.getChildAt(i), tag)?.let { return it }
            }
        }
        return null
    }

    /** Captures [view] into a rounded bitmap and returns coordinates relative to the overlay. */
    fun capture(activity: Activity, view: View, windowRoot: ViewGroup? = null): Snapshot? {
        val w = view.width
        val h = view.height
        if (w <= 0 || h <= 0) return null
        val decor = rootOf(activity, windowRoot)
        val loc = IntArray(2)
        view.getLocationInWindow(loc)
        val dloc = IntArray(2)
        decor?.getLocationInWindow(dloc)
        val x = (loc[0] - dloc[0]).toFloat()
        val y = (loc[1] - dloc[1]).toFloat()
        val bmp = try {
            val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val c = Canvas(b)
            val radius = 16f * view.resources.displayMetrics.density
            val path = Path()
            path.addRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), radius, radius, Path.Direction.CW)
            c.clipPath(path)
            view.draw(c)
            b
        } catch (t: Throwable) {
            null
        }
        return Snapshot(bmp, x, y, w.toFloat(), h.toFloat())
    }

    /** Snapshot that hides the anchor view while the scene plays so the real card is not visible twice. */
    private fun hideAndCapture(activity: Activity, view: View, windowRoot: ViewGroup? = null): Snapshot? {
        val snap = capture(activity, view, windowRoot) ?: return null
        view.alpha = 0f
        return snap
    }

    private fun restore(view: View?) {
        runCatching { if (view != null && view.alpha == 0f) view.alpha = 1f }
    }

    /**
     * Delete / dismiss: a monster or machine grabs the card and drags it off.
     * [action] removes the item mid-scene; [onFinished] runs after the scene ends.
     */
    fun snatch(activity: Activity?, anchor: View?, windowRoot: ViewGroup? = null, onFinished: (() -> Unit)? = null, action: () -> Unit) {
        val act = activity
        if (act == null || anchor == null) { runCatching(action); onFinished?.invoke(); return }
        val snap = hideAndCapture(act, anchor, windowRoot)
        val ov = overlayOf(rootOf(act, windowRoot))
        if (snap == null || snap.bitmap == null || ov == null) {
            restore(anchor); runCatching(action); onFinished?.invoke(); return
        }
        val idx = next(snatchCounter, SnatchScenes.count + AnimeSnatchScenes.count)
        val effect = if (idx < SnatchScenes.count) {
            SnatchScenes.create(idx, act, snap, action) {
                restore(anchor)
                onFinished?.invoke()
            }
        } else {
            AnimeSnatchScenes.create(idx - SnatchScenes.count, act, snap, action) {
                restore(anchor)
                onFinished?.invoke()
            }
        }
        ov.enqueue(effect)
    }

    /** Multi-delete / whole-area effect: one large scene sweeps across the list area. */
    fun snatchArea(activity: Activity?, area: View?, windowRoot: ViewGroup? = null, onFinished: (() -> Unit)? = null, action: () -> Unit) {
        val act = activity
        if (act == null || area == null) { runCatching(action); onFinished?.invoke(); return }
        val snap = hideAndCapture(act, area, windowRoot)
        val ov = overlayOf(rootOf(act, windowRoot))
        if (snap == null || snap.bitmap == null || ov == null) {
            restore(area); runCatching(action); onFinished?.invoke(); return
        }
        val idx = next(areaSnatchCounter, AreaScenes.count + AnimeAreaScenes.count)
        val effect = if (idx < AreaScenes.count) {
            AreaScenes.create(idx, act, snap, action) {
                restore(area)
                onFinished?.invoke()
            }
        } else {
            AnimeAreaScenes.create(idx - AreaScenes.count, act, snap, action) {
                restore(area)
                onFinished?.invoke()
            }
        }
        ov.enqueue(effect)
    }

    /** Cancel: blades, lasers or saws slice the card into pieces that fall away. */
    fun slice(activity: Activity?, anchor: View?, windowRoot: ViewGroup? = null, onFinished: (() -> Unit)? = null, action: () -> Unit) {
        val act = activity
        if (act == null || anchor == null) { runCatching(action); onFinished?.invoke(); return }
        val snap = hideAndCapture(act, anchor, windowRoot)
        val ov = overlayOf(rootOf(act, windowRoot))
        if (snap == null || snap.bitmap == null || ov == null) {
            restore(anchor); runCatching(action); onFinished?.invoke(); return
        }
        val idx = next(sliceCounter, SliceScenes.count + AnimeSliceScenes.count)
        val effect = if (idx < SliceScenes.count) {
            SliceScenes.create(idx, act, snap, action) {
                restore(anchor)
                onFinished?.invoke()
            }
        } else {
            AnimeSliceScenes.create(idx - SliceScenes.count, act, snap, action) {
                restore(anchor)
                onFinished?.invoke()
            }
        }
        ov.enqueue(effect)
    }

    /** Download started / queued: a short cinematic burst around the card. */
    fun celebrate(activity: Activity?, anchor: View? = null, windowRoot: ViewGroup? = null) {
        val act = activity ?: return
        val snap = if (anchor != null) capture(act, anchor, windowRoot) else null
        val ov = overlayOf(rootOf(act, windowRoot))
        if (ov == null) { snap?.recycle(); return }
        val idx = next(celebrateCounter, SparkScenes.count + AnimeSparkScenes.celebrateCount)
        val effect = if (idx < SparkScenes.count) SparkScenes.celebrate(idx, act, snap)
        else AnimeSparkScenes.celebrate(idx - SparkScenes.count, act, snap)
        ov.enqueue(effect)
        if (snap != null && snap.bitmap != null) {
            // leave the original untouched: SparkScenes only reads the snapshot
        }
    }

    fun pauseFx(activity: Activity?, anchor: View?, windowRoot: ViewGroup? = null) {
        val act = activity ?: return
        val snap = anchor?.let { capture(act, it, windowRoot) } ?: return
        val ov = overlayOf(rootOf(act, windowRoot)) ?: return
        val idx = next(pauseCounter, 2 + AnimeSparkScenes.pauseCount)
        val effect = if (idx < 2) SparkScenes.pause(idx, act, snap)
        else AnimeSparkScenes.pause(idx - 2, act, snap)
        ov.enqueue(effect)
    }

    fun resumeFx(activity: Activity?, anchor: View?, windowRoot: ViewGroup? = null) {
        val act = activity ?: return
        val snap = anchor?.let { capture(act, it, windowRoot) } ?: return
        val ov = overlayOf(rootOf(act, windowRoot)) ?: return
        val idx = next(resumeCounter, 2 + AnimeSparkScenes.resumeCount)
        val effect = if (idx < 2) SparkScenes.resume(idx, act, snap)
        else AnimeSparkScenes.resume(idx - 2, act, snap)
        ov.enqueue(effect)
    }

    fun copyFx(activity: Activity?, anchor: View?, windowRoot: ViewGroup? = null) {
        val act = activity ?: return
        val snap = anchor?.let { capture(act, it, windowRoot) } ?: return
        val ov = overlayOf(rootOf(act, windowRoot)) ?: return
        val idx = next(copyCounter, 3 + AnimeSparkScenes.copyCount)
        val effect = if (idx < 3) SparkScenes.copy(idx, act, snap)
        else AnimeSparkScenes.copy(idx - 3, act, snap)
        ov.enqueue(effect)
    }
}
