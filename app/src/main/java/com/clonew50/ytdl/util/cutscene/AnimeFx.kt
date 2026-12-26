package com.clonew50.ytdl.util.cutscene

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.cos
import kotlin.math.sin

/**
 * Vector effects shared by the anime-styled cut scenes: speed lines, energy
 * beams, shock rings, sword slashes, auras, particles and impact frames.
 * Everything is drawn on a plain Canvas so a scene needs no assets.
 */
internal object AnimeFx {

    private val PI_F = Math.PI.toFloat()

    fun rad(deg: Float): Float = deg * PI_F / 180f

    /** Soft radial glow using a radial gradient with transparent edge. */
    fun glow(canvas: Canvas, cx: Float, cy: Float, radius: Float, color: Int, alpha: Int) {
        if (radius <= 0.5f || alpha <= 0) return
        val a = alpha.coerceIn(0, 255)
        val center = (color and 0x00FFFFFF) or (a shl 24)
        val edge = color and 0x00FFFFFF
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(cx, cy, radius, center, edge, Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, radius, p)
    }

    /** Elliptical glow, used for auras around wide cards. */
    fun glowOval(canvas: Canvas, cx: Float, cy: Float, rx: Float, ry: Float, color: Int, alpha: Int) {
        if (rx <= 0.5f || ry <= 0.5f || alpha <= 0) return
        canvas.save()
        canvas.translate(cx, cy)
        canvas.scale(1f, ry / rx)
        glow(canvas, 0f, 0f, rx, color, alpha)
        canvas.restore()
    }

    /** Manga focus/speed lines converging toward (cx, cy). */
    fun speedLines(
        canvas: Canvas,
        cx: Float, cy: Float,
        innerR: Float, outerR: Float,
        count: Int,
        color: Int, alpha: Int,
        phase: Float = 0f,
        width: Float = 2.5f
    ) {
        if (alpha <= 0 || outerR <= innerR) return
        val p = CutDraw.stroke(color, width, Paint.Cap.ROUND)
        p.alpha = alpha.coerceIn(0, 255)
        for (i in 0 until count) {
            val seed = i * 1.618f
            val ang = rad(i * (360f / count) + sin(seed) * 7f + phase * 20f)
            val r0 = innerR * (0.85f + 0.25f * sin(seed * 3f))
            val r1 = outerR * (0.88f + 0.22f * cos(seed * 2f))
            val ca = cos(ang)
            val sa = sin(ang)
            p.strokeWidth = width * (0.6f + 0.8f * ((i % 3) / 2f))
            canvas.drawLine(cx + ca * r0, cy + sa * r0, cx + ca * r1, cy + sa * r1, p)
        }
    }

    /** Layered energy beam from (x1,y1) to (x2,y2). */
    fun beam(canvas: Canvas, x1: Float, y1: Float, x2: Float, y2: Float, width: Float, core: Int, glow: Int, alpha: Int) {
        if (alpha <= 0 || width <= 0f) return
        val a = alpha.coerceIn(0, 255)
        canvas.drawLine(x1, y1, x2, y2, CutDraw.stroke(glow, width * 2.6f).also { it.alpha = (a * 0.45f).toInt() })
        canvas.drawLine(x1, y1, x2, y2, CutDraw.stroke(glow, width * 1.5f).also { it.alpha = (a * 0.8f).toInt() })
        canvas.drawLine(x1, y1, x2, y2, CutDraw.stroke(core, width).also { it.alpha = a })
        canvas.drawLine(x1, y1, x2, y2, CutDraw.stroke(0xFFFFFFFF.toInt(), width * 0.4f).also { it.alpha = a })
    }

    /** Expanding ring, optional vertical squash for a ground shockwave. */
    fun ring(canvas: Canvas, cx: Float, cy: Float, r: Float, color: Int, width: Float, alpha: Int, squashY: Float = 1f) {
        if (alpha <= 0 || r <= 0.5f) return
        val p = CutDraw.stroke(color, width)
        p.alpha = alpha.coerceIn(0, 255)
        canvas.drawOval(RectF(cx - r, cy - r * squashY, cx + r, cy + r * squashY), p)
    }

    /** Tapered crescent slash travelling along a radius. */
    fun slashArc(
        canvas: Canvas,
        cx: Float, cy: Float,
        r: Float,
        angleDeg: Float, sweepDeg: Float,
        width: Float,
        color: Int, alpha: Int
    ) {
        if (alpha <= 0 || r <= 0.5f || width <= 0f) return
        val rect = RectF(cx - r, cy - r, cx + r, cy + r)
        val p = CutDraw.stroke(color, width * 2.2f, Paint.Cap.ROUND)
        p.alpha = (alpha * 0.35f).toInt().coerceIn(0, 255)
        canvas.drawArc(rect, angleDeg, sweepDeg, false, p)
        val core = CutDraw.stroke(color, width, Paint.Cap.ROUND)
        core.alpha = alpha.coerceIn(0, 255)
        canvas.drawArc(rect, angleDeg, sweepDeg, false, core)
        val hot = CutDraw.stroke(0xFFFFFFFF.toInt(), width * 0.35f, Paint.Cap.ROUND)
        hot.alpha = alpha.coerceIn(0, 255)
        canvas.drawArc(rect, angleDeg, sweepDeg * 0.82f, false, hot)
    }

    /** Straight slash streak with a bright core and tapered ends. */
    fun slashLine(canvas: Canvas, x1: Float, y1: Float, x2: Float, y2: Float, width: Float, color: Int, alpha: Int) {
        if (alpha <= 0 || width <= 0f) return
        val a = alpha.coerceIn(0, 255)
        canvas.drawLine(x1, y1, x2, y2, CutDraw.stroke(color, width * 2.4f).also { it.alpha = (a * 0.35f).toInt() })
        canvas.drawLine(x1, y1, x2, y2, CutDraw.stroke(color, width * 1.4f).also { it.alpha = (a * 0.75f).toInt() })
        canvas.drawLine(x1, y1, x2, y2, CutDraw.stroke(0xFFFFFFFF.toInt(), width * 0.55f).also { it.alpha = a })
    }

    /** Full-screen impact flash used between anime beats. */
    fun flash(canvas: Canvas, color: Int, alpha: Int) {
        if (alpha <= 0) return
        val p = CutDraw.fill(color, alpha.coerceIn(0, 255))
        canvas.drawRect(0f, 0f, canvas.width.toFloat(), canvas.height.toFloat(), p)
    }

    /** Deterministic burst of sparks around (cx, cy). */
    fun sparks(
        canvas: Canvas,
        cx: Float, cy: Float,
        count: Int, radius: Float,
        color: Int, alpha: Int,
        seed: Float = 0f,
        streak: Boolean = true
    ) {
        if (alpha <= 0 || count <= 0) return
        val a = alpha.coerceIn(0, 255)
        val p = CutDraw.stroke(color, 2.5f)
        p.alpha = a
        for (i in 0 until count) {
            val s = seed + i * 2.399f
            val ang = rad(i * (360f / count) + sin(s) * 14f)
            val dist = radius * (0.45f + 0.55f * kotlin.math.abs(sin(s * 1.7f)))
            val ca = cos(ang)
            val sa = sin(ang)
            val x = cx + ca * dist
            val y = cy + sa * dist
            if (streak) {
                val len = (4f + 7f * kotlin.math.abs(cos(s * 3f)))
                canvas.drawLine(x - ca * len, y - sa * len, x, y, p)
            } else {
                canvas.drawCircle(x, y, 2.2f + (i % 3) * 0.9f, CutDraw.fill(color, a))
            }
        }
    }

    /** Anime flame silhouette rising from a base point. */
    fun flame(canvas: Canvas, x: Float, baseY: Float, w: Float, h: Float, color: Int, alpha: Int, seed: Float = 0f) {
        if (alpha <= 0 || h <= 1f) return
        val sway = sin(seed + w * 0.13f) * w * 0.35f
        val path = Path()
        path.moveTo(x - w, baseY)
        path.cubicTo(x - w * 1.1f, baseY - h * 0.35f, x - w * 0.35f + sway, baseY - h * 0.55f, x + sway * 0.6f, baseY - h)
        path.cubicTo(x + w * 0.4f + sway, baseY - h * 0.55f, x + w * 1.15f, baseY - h * 0.3f, x + w, baseY)
        path.quadTo(x, baseY + w * 0.25f, x - w, baseY)
        path.close()
        canvas.drawPath(path, CutDraw.fill(color, alpha.coerceIn(0, 255)))
    }

    /** Rising aura tongues around an ellipse (power-up energy). */
    fun aura(canvas: Canvas, cx: Float, cy: Float, rx: Float, ry: Float, color: Int, alpha: Int, t: Float, count: Int = 9) {
        if (alpha <= 0) return
        for (i in 0 until count) {
            val f = i.toFloat() / count
            val ang = rad(f * 360f + t * 40f)
            val bx = cx + cos(ang) * rx * 0.8f
            val by = cy + sin(ang) * ry * 0.75f
            val h = (rx * 0.5f + ry * 0.5f) * (0.55f + 0.35f * sin(t * 12f + i * 1.7f))
            val sway = sin(t * 9f + i * 2.1f) * rx * 0.12f
            val path = Path()
            path.moveTo(bx - rx * 0.13f, by)
            path.quadTo(bx - rx * 0.1f + sway, by - h * 0.5f, bx + sway, by - h)
            path.quadTo(bx + rx * 0.1f + sway, by - h * 0.5f, bx + rx * 0.13f, by)
            path.close()
            canvas.drawPath(path, CutDraw.fill(color, (alpha * (0.55f + 0.45f * sin(i + t * 8f))).toInt().coerceIn(0, 255)))
        }
    }

    /** Tech / magic circle: concentric rings with tick marks and rotating arcs. */
    fun magicCircle(canvas: Canvas, cx: Float, cy: Float, r: Float, color: Int, alpha: Int, rot: Float, squashY: Float = 0.42f) {
        if (alpha <= 0 || r <= 1f) return
        val a = alpha.coerceIn(0, 255)
        canvas.save()
        canvas.translate(cx, cy)
        canvas.scale(1f, squashY)
        val ring = CutDraw.stroke(color, 3f)
        ring.alpha = a
        canvas.drawCircle(0f, 0f, r, ring)
        val inner = CutDraw.stroke(color, 2f)
        inner.alpha = (a * 0.75f).toInt()
        canvas.drawCircle(0f, 0f, r * 0.72f, inner)
        val arc = CutDraw.stroke(color, 4f)
        arc.alpha = a
        for (i in 0 until 3) {
            canvas.drawArc(RectF(-r * 0.86f, -r * 0.86f, r * 0.86f, r * 0.86f), rot + i * 120f, 62f, false, arc)
        }
        val tick = CutDraw.stroke(color, 2f)
        tick.alpha = (a * 0.8f).toInt()
        for (i in 0 until 12) {
            val ang = rad(i * 30f - rot * 0.5f)
            val c = cos(ang)
            val s = sin(ang)
            canvas.drawLine(c * r * 0.78f, s * r * 0.78f, c * r * 0.96f, s * r * 0.96f, tick)
        }
        // inscribed star / rune polygon
        val star = Path()
        val pts = 6
        for (i in 0 until pts * 2) {
            val ang = rad(i * 180f / pts - rot * 0.3f)
            val rr = if (i % 2 == 0) r * 0.68f else r * 0.32f
            val x = cos(ang) * rr
            val y = sin(ang) * rr
            if (i == 0) star.moveTo(x, y) else star.lineTo(x, y)
        }
        star.close()
        canvas.drawPath(star, CutDraw.stroke(color, 2f).also { it.alpha = (a * 0.65f).toInt() })
        canvas.restore()
    }

    /** Katana-like blade polygon pointing from (x1,y1) to the tip (x2,y2). */
    fun blade(canvas: Canvas, x1: Float, y1: Float, x2: Float, y2: Float, width: Float, color: Int, alpha: Int) {
        if (alpha <= 0 || width <= 0f) return
        val dx = x2 - x1
        val dy = y2 - y1
        val len = kotlin.math.hypot(dx, dy).coerceAtLeast(1f)
        val nx = -dy / len * width * 0.5f
        val ny = dx / len * width * 0.5f
        val path = Path()
        path.moveTo(x1 + nx, y1 + ny)
        path.lineTo(x1 - nx, y1 - ny)
        path.lineTo(x2 - nx * 0.25f, y2 - ny * 0.25f)
        path.lineTo(x2 + dx / len * width * 1.6f, y2 + dy / len * width * 1.6f)
        path.close()
        canvas.drawPath(path, CutDraw.fill(color, alpha.coerceIn(0, 255)))
        canvas.drawLine(x1, y1, x2, y2, CutDraw.stroke(0xFFFFFFFF.toInt(), width * 0.22f).also { it.alpha = alpha.coerceIn(0, 255) })
    }

    /** Swirling battle aura spiral around a point. */
    fun spiral(canvas: Canvas, cx: Float, cy: Float, r: Float, color: Int, alpha: Int, rot: Float, arms: Int = 3) {
        if (alpha <= 0 || r <= 1f) return
        val p = CutDraw.stroke(color, 4f)
        p.alpha = alpha.coerceIn(0, 255)
        for (a in 0 until arms) {
            val path = Path()
            for (i in 0..24) {
                val f = i / 24f
                val rad = r * f
                val ang = rad(rot + a * 360f / arms + f * 300f)
                val x = cx + cos(ang) * rad
                val y = cy + sin(ang) * rad
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            canvas.drawPath(path, p)
        }
    }

    /** Small floating sakura petal. */
    fun petal(canvas: Canvas, x: Float, y: Float, size: Float, rotDeg: Float, color: Int, alpha: Int) {
        if (alpha <= 0) return
        canvas.save()
        canvas.translate(x, y)
        canvas.rotate(rotDeg)
        val path = Path()
        path.moveTo(0f, -size)
        path.cubicTo(size * 0.95f, -size * 0.55f, size * 0.75f, size * 0.7f, 0f, size)
        path.cubicTo(-size * 0.75f, size * 0.7f, -size * 0.95f, -size * 0.55f, 0f, -size)
        path.close()
        canvas.drawPath(path, CutDraw.fill(color, alpha.coerceIn(0, 255)))
        canvas.restore()
    }

    /** Scattered ink/ash particles drifting away from a centre. */
    fun embers(canvas: Canvas, cx: Float, cy: Float, count: Int, spread: Float, progress: Float, color: Int, alpha: Int, seed: Float = 0f) {
        if (alpha <= 0) return
        for (i in 0 until count) {
            val s = seed + i * 1.913f
            val ang = rad(i * (360f / count) + sin(s) * 22f)
            val dist = spread * (0.15f + 0.85f * progress) * (0.55f + 0.45f * kotlin.math.abs(cos(s * 2.2f)))
            val x = cx + cos(ang) * dist
            val y = cy + sin(ang) * dist + progress * progress * spread * 0.35f
            val r = (1.6f + (i % 4) * 1.1f) * (1f - progress * 0.6f)
            canvas.drawCircle(x, y, r.coerceAtLeast(0.6f), CutDraw.fill(color, (alpha * (1f - progress * 0.5f)).toInt().coerceIn(0, 255)))
        }
    }
    /** Radial shards + shock arcs used at an impact point (reads [aftershock] 1->0). */
    fun explosionShards(
        canvas: Canvas,
        cx: Float, cy: Float,
        count: Int,
        radius: Float,
        color: Int = 0xFFFFFFFF.toInt(),
        aftershock: Float = 1f
    ) {
        if (aftershock <= 0f) return
        val a = (aftershock * 255f).toInt().coerceIn(0, 255)
        val p = CutDraw.stroke(color, 3f)
        p.alpha = a
        for (i in 0 until count) {
            val ang = rad(i * (360f / count) + sin(i * 3.1f) * 18f)
            val ca = cos(ang)
            val sa = sin(ang)
            val r0 = radius * (0.15f + 0.35f * (i % 3) / 2f)
            val r1 = radius * (0.55f + 0.45f * kotlin.math.abs(sin(i * 1.7f)))
            canvas.drawLine(cx + ca * r0, cy + sa * r0, cx + ca * r1, cy + sa * r1, p)
            val tip = Path()
            val tx = cx + ca * r1
            val ty = cy + sa * r1
            tip.moveTo(tx + ca * 12f, ty + sa * 12f)
            tip.lineTo(tx - sa * 5f, ty + ca * 5f)
            tip.lineTo(tx + sa * 5f, ty - ca * 5f)
            tip.close()
            canvas.drawPath(tip, CutDraw.fill(color, a))
        }
        glow(canvas, cx, cy, radius * 0.55f, color, (a * 0.6f).toInt().coerceIn(0, 255))
    }

}
