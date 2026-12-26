package com.clonew50.ytdl.util.cutscene

import android.app.Activity
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.clonew50.ytdl.util.cutscene.CutSceneFx.Snapshot
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/** Hand-drawn vector helpers shared by every action cut scene. */
internal object CutDraw {

    fun fill(color: Int): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.FILL
    }

    fun fill(color: Int, alpha: Int): Paint = fill(color).apply { this.alpha = alpha }

    fun stroke(color: Int, width: Float, cap: Paint.Cap = Paint.Cap.ROUND): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = width
            strokeCap = cap
            strokeJoin = Paint.Join.ROUND
        }

    fun clamp01(v: Float): Float = v.coerceIn(0f, 1f)

    /** Normalised progress of [t] inside the [a]..[b] window. */
    fun seg(t: Float, a: Float, b: Float): Float = clamp01((t - a) / (b - a))

    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    fun easeOut(t: Float): Float = 1f - (1f - t) * (1f - t)

    fun easeIn(t: Float): Float = t * t

    fun easeInOut(t: Float): Float =
        if (t < 0.5f) 2f * t * t else 1f - (-2f * t + 2f).pow(2) / 2f

    fun easeOutBack(t: Float): Float {
        val c1 = 1.70158f
        val c3 = c1 + 1f
        return 1f + c3 * (t - 1f).pow(3) + c1 * (t - 1f).pow(2)
    }

    fun star(canvas: Canvas, cx: Float, cy: Float, outer: Float, inner: Float, points: Int, rotationDeg: Float, color: Int, alpha: Int = 255) {
        if (outer <= 0.5f || alpha <= 0) return
        val p = fill(color, alpha)
        val path = Path()
        val step = Math.PI.toFloat() / points
        var angle = (rotationDeg - 90f) * Math.PI.toFloat() / 180f
        for (i in 0 until points * 2) {
            val radius = if (i % 2 == 0) outer else inner
            val x = cx + cos(angle) * radius
            val y = cy + sin(angle) * radius
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            angle += step
        }
        path.close()
        canvas.drawPath(path, p)
    }

    fun sparkle(canvas: Canvas, x: Float, y: Float, r: Float, color: Int, alpha: Int = 255) {
        star(canvas, x, y, r, r * 0.22f, 4, 0f, color, alpha)
    }

    /** Lightning bolt polyline between two points with deterministic jitter. */
    fun lightning(canvas: Canvas, x1: Float, y1: Float, x2: Float, y2: Float, seed: Float, width: Float, color: Int, alpha: Int = 255) {
        if (alpha <= 0) return
        val p = stroke(color, width)
        p.alpha = alpha
        val path = Path()
        path.moveTo(x1, y1)
        val steps = 6
        val dx = x2 - x1
        val dy = y2 - y1
        val len = kotlin.math.sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
        val nx = -dy / len
        val ny = dx / len
        for (i in 1 until steps) {
            val f = i / steps.toFloat()
            val jitter = sin(seed + i * 2.3f) * len * 0.09f
            path.lineTo(x1 + dx * f + nx * jitter, y1 + dy * f + ny * jitter)
        }
        path.lineTo(x2, y2)
        canvas.drawPath(path, p)
    }

    fun cloud(canvas: Canvas, cx: Float, cy: Float, w: Float, color: Int, alpha: Int = 255) {
        val p = fill(color, alpha)
        val r = w * 0.28f
        canvas.drawCircle(cx - r * 1.3f, cy + r * 0.25f, r * 0.85f, p)
        canvas.drawCircle(cx, cy, r * 1.25f, p)
        canvas.drawCircle(cx + r * 1.4f, cy + r * 0.2f, r * 0.95f, p)
        canvas.drawRoundRect(RectF(cx - r * 2.1f, cy, cx + r * 2.2f, cy + r * 0.9f), r * 0.45f, r * 0.45f, p)
    }

    fun drop(canvas: Canvas, x: Float, y: Float, size: Float, color: Int, alpha: Int = 255) {
        if (alpha <= 0) return
        val p = fill(color, alpha)
        val path = Path()
        path.moveTo(x, y - size)
        path.cubicTo(x + size * 0.9f, y - size * 0.1f, x + size * 0.75f, y + size * 0.8f, x, y + size * 0.8f)
        path.cubicTo(x - size * 0.75f, y + size * 0.8f, x - size * 0.9f, y - size * 0.1f, x, y - size)
        path.close()
        canvas.drawPath(path, p)
    }

    /** Rectangular card-local half-plane path cut by the line through (x1,y1)-(x2,y2) on the chosen side. */
    fun halfPlane(w: Float, h: Float, x1: Float, y1: Float, x2: Float, y2: Float, keepLeft: Boolean): Path {
        val hw = w / 2f
        val hh = h / 2f
        val dx = x2 - x1
        val dy = y2 - y1
        // signed distance positive on the left side of the direction vector
        fun side(px: Float, py: Float): Float = if (keepLeft) dx * (py - y1) - dy * (px - x1) else -(dx * (py - y1) - dy * (px - x1))
        val corners = floatArrayOf(-hw, -hh, hw, -hh, hw, hh, -hw, hh)
        val out = ArrayList<Float>()
        for (i in 0 until 4) {
            val ax = corners[i * 2]
            val ay = corners[i * 2 + 1]
            val bx = corners[((i + 1) % 4) * 2]
            val by = corners[((i + 1) % 4) * 2 + 1]
            val sa = side(ax, ay)
            val sb = side(bx, by)
            if (sa >= 0f) { out.add(ax); out.add(ay) }
            if ((sa >= 0f) != (sb >= 0f)) {
                val f = sa / (sa - sb)
                out.add(ax + (bx - ax) * f)
                out.add(ay + (by - ay) * f)
            }
        }
        val path = Path()
        if (out.size >= 6) {
            path.moveTo(out[0], out[1])
            var i = 2
            while (i + 1 < out.size) {
                path.lineTo(out[i], out[i + 1])
                i += 2
            }
            path.close()
        }
        return path
    }
}

/**
 * Base for scenes that animate the captured card snapshot. The scene fires
 * [action] at [actionAt] (fraction of its timeline) and [onFinished] once the
 * whole cut scene ends, so the card stays hidden until the monster or blade
 * has completely left the screen.
 */
abstract class CardSceneEffect(
    durationMs: Long,
    protected val activity: Activity,
    protected val snap: Snapshot,
    protected val action: (() -> Unit)?,
    protected val onFinished: (() -> Unit)?,
    private val actionAt: Float = 0f,
    cinematic: Boolean = true
) : CutSceneEffect(durationMs, 0L, cinematic) {

    protected val d: Float = activity.resources.displayMetrics.density
    private var acted = false

    protected fun fireAction(t: Float) {
        if (!acted && action != null && t >= actionAt) {
            acted = true
            runCatching { action?.invoke() }
        }
    }

    protected fun drawCard(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        rot: Float = 0f,
        scale: Float = 1f,
        alpha: Int = 255
    ): Int {
        val bmp = snap.bitmap ?: return 255
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        p.alpha = alpha.coerceIn(0, 255)
        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(rot)
        canvas.scale(scale, scale)
        canvas.drawBitmap(
            bmp, null,
            RectF(-snap.width / 2f, -snap.height / 2f, snap.width / 2f, snap.height / 2f),
            p
        )
        canvas.restore()
        return alpha.coerceIn(0, 255)
    }

    /**
     * Draws the card clipped to [piece]. The piece path is expressed in card
     * local coordinates (origin at the card centre).
     */
    protected fun drawCardPiece(
        canvas: Canvas,
        piece: Path,
        cx: Float,
        cy: Float,
        rot: Float = 0f,
        alpha: Int = 255
    ) {
        val bmp = snap.bitmap ?: return
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        p.alpha = alpha.coerceIn(0, 255)
        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(rot)
        canvas.clipPath(piece)
        canvas.drawBitmap(
            bmp, null,
            RectF(-snap.width / 2f, -snap.height / 2f, snap.width / 2f, snap.height / 2f),
            p
        )
        canvas.restore()
    }

    override fun onDone() {
        if (!acted) {
            acted = true
            runCatching { action?.invoke() }
        }
        runCatching { onFinished?.invoke() }
        snap.recycle()
    }
}
