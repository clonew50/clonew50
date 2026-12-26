package com.clonew50.ytdl.util.cutscene

import android.app.Activity
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.clonew50.ytdl.util.cutscene.CutSceneFx.Snapshot
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Anime-style cancel cut scenes: breathing-style sword arcs, thunder flashes,
 * energy crescents, ice shatter, light spears and spirit reaper scythes.
 */
object AnimeSliceScenes {
    const val count = 12

    fun create(index: Int, activity: Activity, snap: Snapshot, action: () -> Unit, onFinished: () -> Unit): CardSceneEffect =
        when (index) {
            0 -> WaterWheel(activity, snap, action, onFinished)
            1 -> ThunderFlash(activity, snap, action, onFinished)
            2 -> CrimsonBarrage(activity, snap, action, onFinished)
            3 -> ThreeSword(activity, snap, action, onFinished)
            4 -> IceShatter(activity, snap, action, onFinished)
            5 -> GetsugaWave(activity, snap, action, onFinished)
            6 -> LightningLance(activity, snap, action, onFinished)
            7 -> BlackWorldSlash(activity, snap, action, onFinished)
            8 -> ReaperScythe(activity, snap, action, onFinished)
            9 -> AirFlick(activity, snap, action, onFinished)
            10 -> FlameArc(activity, snap, action, onFinished)
            else -> LightSpears(activity, snap, action, onFinished)
        }
}

private fun srad(deg: Float): Float = (deg * PI / 180.0).toFloat()

/** Half-card path cut by a line through the centre at [angDeg]. */
private fun cutHalf(w: Float, h: Float, angDeg: Float, keepLeft: Boolean): Path {
    val r = srad(angDeg)
    val dx = cos(r) * 1000f
    val dy = sin(r) * 1000f
    return CutDraw.halfPlane(w, h, -dx, -dy, dx, dy, keepLeft)
}

/** Horizontal strip [i] of [n] covering the card. */
private fun hStrip(w: Float, h: Float, i: Int, n: Int): Path {
    val top = -h / 2f + h * i / n
    val bot = -h / 2f + h * (i + 1) / n
    return Path().apply { addRect(-w / 2f, top, w / 2f, bot, Path.Direction.CW) }
}

/** Diagonal-wedge shard of the card. */
private fun wedge(w: Float, h: Float, a0: Float, a1: Float): Path {
    val cx = 0f
    val cy = 0f
    val big = hypot(w, h) * 1.2f
    val r0 = srad(a0)
    val r1 = srad(a1)
    return Path().apply {
        moveTo(cx, cy)
        lineTo(cx + cos(r0) * big, cy + sin(r0) * big)
        lineTo(cx + cos(r1) * big, cy + sin(r1) * big)
        close()
    }
}

/** 1. A blue water wheel spins through the card; waves curl off its rim as four quarters scatter. */
private class WaterWheel(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1150, a, s, act, fin, actionAt = 0.24f) {
    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val blue = 0xFF3B82F6.toInt()
        val aqua = 0xFF93E9FF.toInt()
        val spin = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.34f))
        val fall = CutDraw.easeIn(CutDraw.seg(t, 0.3f, 0.92f))
        val fade = CutDraw.seg(t, 0.76f, 1f)
        val alpha = (255 * (1f - fade)).toInt().coerceIn(0, 255)
        val w = snap.width
        val h = snap.height
        // water wheel arcs revolving around the card centre
        val wheelR = Math.max(w, h) * (0.55f + spin * 0.25f)
        for (i in 0 until 8) {
            val ang = spin * 420f + i * 45f
            AnimeFx.slashArc(canvas, snap.cx, snap.cy, wheelR, ang, 52f, 7f * d, if (i % 2 == 0) aqua else blue, ((230 * (1f - fade)) * spin).toInt().coerceIn(0, 230))
        }
        AnimeFx.ring(canvas, snap.cx, snap.cy, wheelR, 0xFFDBF4FF.toInt(), 4f * d, (190 * spin * (1f - fade)).toInt())
        // droplets flung off the rim
        for (i in 0 until 18) {
            val ang = srad(i * 20f + spin * 200f)
            val dist = wheelR * (0.6f + CutDraw.seg(t, 0.1f, 0.9f) * 0.9f)
            val px = snap.cx + cos(ang) * dist
            val py = snap.cy + sin(ang) * dist + fall * fall * 90f * d
            CutDraw.drop(canvas, px, py, (6f + (i % 3) * 2f) * d, if (i % 2 == 0) aqua else blue, (210 * (1f - fade)).toInt())
        }
        // four quarters fly apart
        val nx = 0.5f
        val ny = 0.5f
        val sep = fall * w * 0.5f
        val drop = fall * fall * h * 1.15f
        drawCardPiece(canvas, cutHalf(w, h, 0f, true), snap.cx - sep, snap.cy - sep * 0.4f + drop, rot = -fall * 34f, alpha = alpha)
        drawCardPiece(canvas, cutHalf(w, h, 0f, false), snap.cx + sep, snap.cy - sep * 0.4f + drop * 1.1f, rot = fall * 28f, alpha = alpha)
        drawCardPiece(canvas, cutHalf(w, h, 90f, true), snap.cx - sep * 0.8f, snap.cy - sep * 0.7f - drop * 0.2f, rot = -fall * 22f, alpha = alpha)
        drawCardPiece(canvas, cutHalf(w, h, 90f, false), snap.cx + sep * 0.8f, snap.cy + sep * 0.8f + drop * 1.2f, rot = fall * 30f, alpha = alpha)
        // bright crossing water flash
        val glint = 1f - CutDraw.seg(t, 0.2f, 0.5f)
        if (t > 0.14f && glint > 0f) {
            AnimeFx.slashLine(canvas, snap.cx - w, snap.cy, snap.cx + w, snap.cy, 7f * d, aqua, (230 * glint).toInt())
            AnimeFx.slashLine(canvas, snap.cx, snap.cy - h, snap.cx, snap.cy + h, 7f * d, aqua, (230 * glint).toInt())
            AnimeFx.explosionShards(canvas, snap.cx, snap.cy, 12, w * 0.9f, aftershock = glint)
        }
    }
}

/** 2. A golden thunder flash crosses the card in one blink with a jagged bolt and afterimage bands. */
private class ThunderFlash(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(900, a, s, act, fin, actionAt = 0.2f) {
    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val gold = 0xFFFFD43B.toInt()
        val hot = 0xFFFFF6B0.toInt()
        val strike = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.2f))
        val fall = CutDraw.easeIn(CutDraw.seg(t, 0.24f, 0.9f))
        val fade = CutDraw.seg(t, 0.74f, 1f)
        val alpha = (255 * (1f - fade)).toInt().coerceIn(0, 255)
        val w = snap.width
        val h = snap.height
        // lightning diagonal bolt
        val x1 = snap.cx - w * 1.1f
        val y1 = snap.cy - h * 1.1f
        val x2 = snap.cx + w * 1.1f
        val y2 = snap.cy + h * 1.1f
        if (strike > 0.02f) {
            val ex = CutDraw.lerp(x1, x2, strike)
            val ey = CutDraw.lerp(y1, y2, strike)
            AnimeFx.beam(canvas, x1, y1, ex, ey, 9f * d, hot, gold, (235 * (1f - fall * 0.8f)).toInt())
            CutDraw.lightning(canvas, x1, y1, ex, ey, t * 40f, 5f * d, gold, (230 * (1f - fade)).toInt())
            for (i in 0 until 5) {
                val f = 0.2f + i * 0.16f
                val bx = CutDraw.lerp(x1, ex, f)
                val by = CutDraw.lerp(y1, ey, f)
                CutDraw.lightning(canvas, bx, by, bx + (40f + i * 15f) * d, by - 50f * d, i * 2f + t * 30f, 3f * d, gold, (210 * (1f - fade)).toInt())
            }
            // yellow afterimage bands moving with the bolt
            for (i in 0 until 4) {
                val off = (i - 1.5f) * 16f * d
                AnimeFx.slashLine(canvas, x1, y1 + off, ex, ey + off, 3f * d, gold, (170 * (1f - fade)).toInt())
            }
        }
        // split halves along the diagonal
        val nx = 0.7071f
        val ny = 0.7071f
        val sep = fall * w * 0.4f
        val drop = fall * fall * h * 1.1f
        drawCardPiece(canvas, cutHalf(w, h, 45f, true), snap.cx - nx * sep, snap.cy - ny * sep + drop, rot = -fall * 32f, alpha = alpha)
        drawCardPiece(canvas, cutHalf(w, h, 45f, false), snap.cx + nx * sep, snap.cy + ny * sep + drop * 1.2f, rot = fall * 38f, alpha = alpha)
        // screen flash at the strike
        val fl = 1f - CutDraw.seg(t, 0.14f, 0.36f)
        if (t > 0.12f && fl > 0f) AnimeFx.flash(canvas, hot, (130 * fl * fl).toInt())
        AnimeFx.sparks(canvas, snap.cx, snap.cy, 16, w * 0.8f * CutDraw.seg(t, 0.16f, 0.8f), gold, (220 * (1f - fade)).toInt(), seed = 3f)
    }
}

/** 3. A crimson blade barrage: six black-red slash lines carve the card into strips that burst apart. */
private class CrimsonBarrage(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1100, a, s, act, fin, actionAt = 0.28f) {
    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val red = 0xFFE11D48.toInt()
        val dark = 0xFF3B0712.toInt()
        val carve = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.3f))
        val burst = CutDraw.easeIn(CutDraw.seg(t, 0.32f, 0.95f))
        val fade = CutDraw.seg(t, 0.74f, 1f)
        val alpha = (255 * (1f - fade)).toInt().coerceIn(0, 255)
        val w = snap.width
        val h = snap.height
        // slash lines sweeping diagonally across the card
        for (i in 0 until 6) {
            val y = -h / 2f + h * (i + 0.5f) / 6f
            val len = w * (1.2f + (i % 2) * 0.3f)
            val p = CutDraw.seg(t, i * 0.035f, 0.26f + i * 0.02f)
            if (p <= 0f) continue
            val sx = snap.cx - len / 2f - snap.cy
            val sy = snap.cy + y
            val ex = CutDraw.lerp(sx, snap.cx + len / 2f + snap.cy, p)
            val ey = CutDraw.lerp(sy, snap.cy + y - h * 0.28f, p)
            AnimeFx.slashLine(canvas, sx, sy, ex, ey, 5f * d * (0.7f + (i % 3) * 0.2f), if (i % 2 == 0) red else dark, (240 * (1f - burst * 0.6f)).toInt())
        }
        // strips flying apart
        for (i in 0 until 6) {
            val dir = if (i % 2 == 0) -1f else 1f
            val out = burst * w * (0.65f + (i % 3) * 0.18f)
            val drop = burst * burst * h * (0.6f + (i % 4) * 0.25f)
            drawCardPiece(
                canvas, hStrip(w, h, i, 6),
                snap.cx + dir * out, snap.cy + drop,
                rot = dir * burst * (40f + i * 9f), alpha = alpha
            )
        }
        // red shock ring at the burst
        val ring = CutDraw.seg(t, 0.3f, 0.8f)
        if (ring > 0f && ring < 1f) {
            AnimeFx.ring(canvas, snap.cx, snap.cy, w * (0.4f + ring * 0.9f), red, 6f * d * (1f - ring), (220 * (1f - ring)).toInt(), 0.6f)
            AnimeFx.sparks(canvas, snap.cx, snap.cy, 22, w * 0.9f * ring, red, (230 * (1f - ring)).toInt(), seed = 11f)
        }
    }
}

/** 4. Three-sword style: three green cuts fire in sequence, splitting the card into six flying triangles. */
private class ThreeSword(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1150, a, s, act, fin, actionAt = 0.3f) {
    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val green = 0xFF34D399.toInt()
        val lime = 0xFFD9F99D.toInt()
        val burst = CutDraw.easeIn(CutDraw.seg(t, 0.34f, 0.96f))
        val fade = CutDraw.seg(t, 0.76f, 1f)
        val alpha = (255 * (1f - fade)).toInt().coerceIn(0, 255)
        val w = snap.width
        val h = snap.height
        // three slash lines: horizontal, +60, -60
        val angles = floatArrayOf(0f, 60f, 120f)
        for (i in 0 until 3) {
            val p = CutDraw.seg(t, 0.02f + i * 0.07f, 0.22f + i * 0.07f)
            if (p <= 0f) continue
            val r = srad(angles[i])
            val dx = cos(r) * w * 1.3f
            val dy = sin(r) * w * 1.3f
            val ex = CutDraw.lerp(snap.cx - dx, snap.cx + dx, p)
            val ey = CutDraw.lerp(snap.cy - dy, snap.cy + dy, p)
            AnimeFx.slashLine(canvas, snap.cx - dx, snap.cy - dy, ex, ey, 6f * d, if (i == 1) lime else green, (245 * (1f - burst * 0.5f)).toInt())
            val glint = 1f - CutDraw.seg(t, 0.18f + i * 0.06f, 0.46f + i * 0.06f)
            if (t > 0.16f + i * 0.06f && glint > 0f) {
                AnimeFx.glow(canvas, snap.cx, snap.cy, w * 0.5f, green, (130 * glint).toInt())
            }
        }
        // six wedge pieces scatter
        for (i in 0 until 6) {
            val mid = i * 60f + 30f
            val ang = srad(mid)
            val rr = burst * w * (0.6f + (i % 2) * 0.25f)
            val px = snap.cx + cos(ang) * rr
            val py = snap.cy + sin(ang) * rr + burst * burst * h * 0.9f
            drawCardPiece(
                canvas, wedge(w, h, mid - 30f, mid + 30f),
                px, py, rot = burst * (i % 2 * 2 - 1) * 70f * (1f + i * 0.1f), alpha = alpha
            )
        }
        // wind blades spinning around the card
        for (i in 0 until 5) {
            val f = (t * 1.8f + i * 0.2f) % 1f
            AnimeFx.slashArc(canvas, snap.cx, snap.cy, w * (0.4f + f * 0.7f), i * 72f + t * 300f, 42f, 4f * d, lime, ((190 * (1f - f) * (1f - fade)).toInt()).coerceIn(0, 190))
        }
    }
}

/** 5. Frost creeps across the card, then it shatters into a dozen ice shards drifting down. */
private class IceShatter(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1150, a, s, act, fin, actionAt = 0.44f) {
    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val ice = 0xFFBAE6FD.toInt()
        val white = 0xFFF0F9FF.toInt()
        val freeze = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.4f))
        val shatter = CutDraw.easeIn(CutDraw.seg(t, 0.42f, 0.96f))
        val fade = CutDraw.seg(t, 0.78f, 1f)
        val alpha = (255 * (1f - fade)).toInt().coerceIn(0, 255)
        val w = snap.width
        val h = snap.height
        // frost ring growing over the card before it shatters
        if (shatter <= 0f) {
            canvas.drawRoundRect(RectF(snap.cx - w / 2f, snap.cy - h / 2f, snap.cx + w / 2f, snap.cy + h / 2f), 14f * d, 14f * d,
                CutDraw.fill(ice, (90 * freeze).toInt()))
            val r = w * 0.55f * freeze
            for (i in 0 until 8) {
                val ang = srad(i * 45f + 10f)
                canvas.drawLine(snap.cx, snap.cy, snap.cx + cos(ang) * r, snap.cy + sin(ang) * r * 0.6f,
                    CutDraw.stroke(white, 2.4f * d).also { it.alpha = (220 * freeze).toInt() })
                val mx = snap.cx + cos(ang) * r * 0.55f
                val my = snap.cy + sin(ang) * r * 0.33f
                for (sg in intArrayOf(-1, 1)) {
                    val ba = ang + sg * 0.9f
                    canvas.drawLine(mx, my, mx + cos(ba) * r * 0.22f, my + sin(ba) * r * 0.14f,
                        CutDraw.stroke(ice, 2f * d).also { it.alpha = (200 * freeze).toInt() })
                }
            }
        }
        // shards (12 wedges) burst outward
        if (t > 0.4f) {
            for (i in 0 until 12) {
                val mid = i * 30f + 15f
                val ang = srad(mid)
                val rr = shatter * w * (0.55f + (i % 3) * 0.22f)
                val px = snap.cx + cos(ang) * rr
                val py = snap.cy + sin(ang) * rr * 0.7f + shatter * shatter * h * 1.15f
                drawCardPiece(canvas, wedge(w, h, mid - 15f, mid + 15f), px, py, rot = shatter * (i % 2 * 2 - 1) * (60f + i * 7f), alpha = alpha)
                // glinting ice edge
                canvas.drawLine(px - 6f * d, py - 6f * d, px + 6f * d, py + 6f * d,
                    CutDraw.stroke(white, 2f * d).also { it.alpha = (200 * (1f - fade)).toInt() })
            }
            // snow mist
            AnimeFx.embers(canvas, snap.cx, snap.cy, 20, w * 1.0f, shatter, white, (210 * (1f - fade)).toInt(), seed = 5f)
            AnimeFx.ring(canvas, snap.cx, snap.cy, w * (0.35f + shatter * 0.9f), ice, 5f * d * (1f - shatter), (220 * (1f - shatter)).toInt())
        }
        // sharp cold flash on the freeze
        val pop = 1f - CutDraw.seg(t, 0.38f, 0.62f)
        if (t > 0.36f && pop > 0f) AnimeFx.flash(canvas, white, (140 * pop * pop).toInt())
    }
}

/** 6. A black-blue crescent energy wave rolls across the card and splits it clean in half. */
private class GetsugaWave(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1050, a, s, act, fin, actionAt = 0.3f) {
    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val W = canvas.width.toFloat()
        val blue = 0xFF2563EB.toInt()
        val black = 0xFF0B1220.toInt()
        val cyan = 0xFF7DD3FC.toInt()
        val sweep = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.4f))
        val fall = CutDraw.easeIn(CutDraw.seg(t, 0.36f, 0.94f))
        val fade = CutDraw.seg(t, 0.74f, 1f)
        val alpha = (255 * (1f - fade)).toInt().coerceIn(0, 255)
        val w = snap.width
        val h = snap.height
        // giant crescent wave sweeping left to right
        val waveX = CutDraw.lerp(-w * 1.2f, W + w * 1.2f, sweep)
        val waveR = h * 0.95f
        canvas.save()
        // crescent path: outer arc and inner cut-out
        val outer = Path()
        outer.addArc(RectF(waveX - waveR, snap.cy - waveR, waveX + waveR * 0.4f, snap.cy + waveR), -75f, 150f)
        val inner = Path()
        inner.addArc(RectF(waveX - waveR * 0.55f, snap.cy - waveR * 0.72f, waveX + waveR * 0.55f, snap.cy + waveR * 0.72f), -75f, 150f)
        val crescent = Path().apply {
            op(outer, inner, Path.Op.DIFFERENCE)
        }
        canvas.drawPath(crescent, CutDraw.fill(black, (235 * (1f - fade)).toInt().coerceIn(0, 235)))
        canvas.drawPath(crescent, CutDraw.stroke(cyan, 5f * d).also { it.alpha = (240 * (1f - fade)).toInt().coerceIn(0, 240) })
        canvas.drawPath(crescent, CutDraw.stroke(blue, 12f * d).also { it.alpha = (120 * (1f - fade)).toInt().coerceIn(0, 120) })
        canvas.restore()
        // trailing energy streaks behind the wave
        for (i in 0 until 5) {
            val yy = snap.cy + (i - 2) * h * 0.17f
            val len = w * (0.7f + (i % 2) * 0.3f)
            AnimeFx.slashLine(canvas, waveX - len, yy, waveX, yy, 4f * d, blue, (180 * (1f - fade) * (1f - sweep * 0.3f)).toInt().coerceIn(0, 180))
        }
        // two halves split horizontally
        val sep = fall * w * 0.34f
        val drop = fall * fall * h * 1.2f
        drawCardPiece(canvas, cutHalf(w, h, 0f, true), snap.cx, snap.cy - sep + drop, rot = -fall * 16f, alpha = alpha)
        drawCardPiece(canvas, cutHalf(w, h, 0f, false), snap.cx, snap.cy + sep + drop * 1.1f, rot = fall * 14f, alpha = alpha)
        // hot cut line
        val glint = 1f - CutDraw.seg(t, 0.28f, 0.62f)
        if (t > 0.24f && glint > 0f) {
            AnimeFx.slashLine(canvas, snap.cx - w * 0.6f, snap.cy, snap.cx + w * 0.6f, snap.cy, 6f * d, cyan, (240 * glint).toInt())
            AnimeFx.explosionShards(canvas, snap.cx, snap.cy, 14, w * 0.9f, aftershock = glint)
        }
    }
}

/** 7. A lightning lance stabs down through the card; violet arcs crawl over the split halves. */
private class LightningLance(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1000, a, s, act, fin, actionAt = 0.26f) {
    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val violet = 0xFFA78BFA.toInt()
        val electric = 0xFF6D9BFF.toInt()
        val pierce = CutDraw.easeIn(CutDraw.seg(t, 0f, 0.26f))
        val fall = CutDraw.easeIn(CutDraw.seg(t, 0.3f, 0.92f))
        val fade = CutDraw.seg(t, 0.74f, 1f)
        val alpha = (255 * (1f - fade)).toInt().coerceIn(0, 255)
        val w = snap.width
        val h = snap.height
        // spear from top of screen
        val spearX = snap.cx + w * 0.15f
        val tipY = CutDraw.lerp(-h * 1.4f, snap.cy + h * 0.4f, pierce)
        AnimeFx.beam(canvas, spearX, -h * 1.2f, spearX, tipY, 10f * d, 0xFFFFFFFF.toInt(), violet, (235 * (1f - fade)).toInt())
        // spearhead triangle
        val head = Path()
        head.moveTo(spearX - 14f * d, tipY - 40f * d)
        head.lineTo(spearX + 14f * d, tipY - 40f * d)
        head.lineTo(spearX, tipY + 8f * d)
        head.close()
        canvas.drawPath(head, CutDraw.fill(electric, (250 * (1f - fade)).toInt().coerceIn(0, 250)))
        canvas.drawPath(head, CutDraw.stroke(0xFFFFFFFF.toInt(), 2.5f * d).also { it.alpha = (240 * (1f - fade)).toInt().coerceIn(0, 240) })
        // branching lightning off the shaft
        for (i in 0 until 6) {
            val yy = CutDraw.lerp(-h, tipY, (i + 0.5f) / 6f)
            val dir = if (i % 2 == 0) 1f else -1f
            CutDraw.lightning(canvas, spearX, yy, spearX + dir * (50f + i * 12f) * d, yy + 40f * d, i + t * 30f, 3f * d, violet, (210 * (1f - fade)).toInt())
        }
        // impact ring where the lance passes the card centre
        val hit = CutDraw.seg(t, 0.24f, 0.6f)
        if (hit > 0f && hit < 1f) {
            AnimeFx.ring(canvas, spearX, snap.cy, w * (0.25f + hit * 0.8f), violet, 6f * d * (1f - hit), (230 * (1f - hit)).toInt(), 0.7f)
            AnimeFx.sparks(canvas, spearX, snap.cy, 18, w * 0.8f * hit, electric, (230 * (1f - hit)).toInt(), seed = 7f)
            AnimeFx.speedLines(canvas, spearX, snap.cy, w * 0.4f, w * (0.8f + hit * 0.5f), 18, violet, (170 * (1f - hit)).toInt(), phase = t)
        }
        // split halves pushed apart sideways
        val sep = fall * w * 0.42f
        val drop = fall * fall * h * 0.9f
        drawCardPiece(canvas, cutHalf(w, h, 90f, true), snap.cx - sep, snap.cy + drop, rot = -fall * 26f, alpha = alpha)
        drawCardPiece(canvas, cutHalf(w, h, 90f, false), snap.cx + sep, snap.cy + drop * 1.1f, rot = fall * 24f, alpha = alpha)
        // arc flashes on the cut edges
        if (t > 0.26f && t < 0.7f) {
            val arcA = (200 * (1f - CutDraw.seg(t, 0.4f, 0.7f))).toInt()
            CutDraw.lightning(canvas, snap.cx, snap.cy - h * 0.5f, snap.cx, snap.cy + h * 0.5f, t * 44f, 3f * d, electric, arcA)
        }
    }
}

/** 8. A black-crimson world-cutting arc spans the screen; the card is halved in a slow dramatic slide. */
private class BlackWorldSlash(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1250, a, s, act, fin, actionAt = 0.46f) {
    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val W = canvas.width.toFloat()
        val H = canvas.height.toFloat()
        val crimson = 0xFFDC2626.toInt()
        val black = 0xFF12060A.toInt()
        // suspense pause: slivers of dark energy converge
        val charge = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.42f))
        val cut = CutDraw.easeOut(CutDraw.seg(t, 0.4f, 0.56f))
        val slide = CutDraw.easeOut(CutDraw.seg(t, 0.54f, 0.94f))
        val fade = CutDraw.seg(t, 0.82f, 1f)
        val alpha = (255 * (1f - fade)).toInt().coerceIn(0, 255)
        val w = snap.width
        val h = snap.height
        // dark pressure aura shrinking toward the card
        AnimeFx.glow(canvas, snap.cx, snap.cy, w * (1.2f - charge * 0.7f), black, (160 * charge * (1f - fade)).toInt())
        if (cut <= 0f) {
            for (i in 0 until 3) {
                val rr = w * (1.15f - charge * 0.35f) - i * 18f * d
                AnimeFx.ring(canvas, snap.cx, snap.cy, rr, black, 4f * d, (170 * charge * (1f - fade)).toInt(), 0.75f)
            }
        }
        // massive arc across the whole screen
        if (cut > 0f) {
            val arcR = Math.max(W, H) * 1.15f
            val sweepDeg = 110f * cut
            AnimeFx.slashArc(canvas, snap.cx, snap.cy, arcR, -145f, sweepDeg, 18f * d, black, (235 * (1f - fade)).toInt().coerceIn(0, 235))
            AnimeFx.slashArc(canvas, snap.cx, snap.cy, arcR, -145f, sweepDeg, 8f * d, crimson, (245 * (1f - fade)).toInt().coerceIn(0, 245))
            AnimeFx.slashArc(canvas, snap.cx, snap.cy, arcR * 0.96f, -145f, sweepDeg, 3f * d, 0xFFFFE4E6.toInt(), (230 * (1f - fade)).toInt().coerceIn(0, 230))
            AnimeFx.flash(canvas, 0xFFFEE2E2.toInt(), (120 * (1f - CutDraw.seg(t, 0.4f, 0.56f))).toInt().coerceIn(0, 120))
        }
        // card halves separated diagonally after the cut
        val sep = slide * w * 0.42f
        val drop = slide * slide * h * 0.35f
        val nx = 0.7071f
        val ny = -0.7071f
        drawCardPiece(canvas, cutHalf(w, h, 45f, true), snap.cx - nx * sep, snap.cy - ny * sep + drop, rot = -slide * 12f, alpha = alpha)
        drawCardPiece(canvas, cutHalf(w, h, 45f, false), snap.cx + nx * sep, snap.cy + ny * sep + drop, rot = slide * 12f, alpha = alpha)
        // lingering white cut seam
        val seam = 1f - CutDraw.seg(t, 0.5f, 0.86f)
        if (t > 0.44f && seam > 0f) {
            val len = Math.max(W, H)
            AnimeFx.slashLine(canvas, snap.cx - len * 0.7f, snap.cy + len * 0.7f, snap.cx + len * 0.7f, snap.cy - len * 0.7f, 6f * d, crimson, (240 * seam).toInt())
            AnimeFx.embers(canvas, snap.cx, snap.cy, 24, w * 1.1f, slide, crimson, (220 * (1f - fade)).toInt(), seed = 13f)
        }
    }
}

/** 9. A spectral reaper scythe swings a green crescent; the card is halved and soul wisps rise. */
private class ReaperScythe(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1150, a, s, act, fin, actionAt = 0.32f) {
    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val jade = 0xFF10B981.toInt()
        val ghost = 0xFFA7F3D0.toInt()
        val dark = 0xFF052E22.toInt()
        val swing = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.36f))
        val fall = CutDraw.easeIn(CutDraw.seg(t, 0.36f, 0.94f))
        val fade = CutDraw.seg(t, 0.76f, 1f)
        val alpha = (255 * (1f - fade)).toInt().coerceIn(0, 255)
        val w = snap.width
        val h = snap.height
        // scythe shaft and curved blade sweeping around
        val pivotX = snap.cx + w * 1.2f
        val pivotY = snap.cy - h * 1.1f
        val swingAng = CutDraw.lerp(-150f, -30f, swing)
        val rAng = srad(swingAng)
        val tipX = pivotX + cos(rAng) * w * 1.8f
        val tipY = pivotY + sin(rAng) * w * 1.8f
        if (swing < 1f || fall < 0.5f) {
            val bladeA = (255 * (1f - fade) * (1f - CutDraw.seg(t, 0.6f, 0.8f))).toInt().coerceIn(0, 255)
            canvas.drawLine(pivotX, pivotY, tipX, tipY, CutDraw.stroke(0xFF1F2937.toInt(), 8f * d).also { it.alpha = bladeA })
            // curved crescent blade at the shaft tip
            val bladePath = Path()
            bladePath.moveTo(tipX, tipY)
            bladePath.quadTo(tipX - 120f * d, tipY + 40f * d, tipX - 150f * d, tipY + 130f * d)
            bladePath.quadTo(tipX - 60f * d, tipY + 70f * d, tipX, tipY)
            bladePath.close()
            canvas.drawPath(bladePath, CutDraw.fill(dark, bladeA))
            canvas.drawPath(bladePath, CutDraw.stroke(ghost, 3f * d).also { it.alpha = bladeA })
            // soul crescent trailing behind
            if (swing > 0.15f) {
                AnimeFx.slashArc(canvas, pivotX, pivotY, w * 1.8f, swingAng - 90f, 120f * swing, 6f * d, jade, (210 * (1f - fade)).toInt().coerceIn(0, 210))
            }
        }
        // card split in diagonal halves
        val sep = fall * w * 0.36f
        val drop = fall * fall * h * 1.1f
        drawCardPiece(canvas, cutHalf(w, h, 110f, true), snap.cx - sep * 0.5f, snap.cy + sep * 0.6f + drop, rot = -fall * 28f, alpha = alpha)
        drawCardPiece(canvas, cutHalf(w, h, 110f, false), snap.cx + sep * 0.5f, snap.cy - sep * 0.6f + drop * 0.85f, rot = fall * 30f, alpha = alpha)
        // rising soul wisps
        val wisps = CutDraw.seg(t, 0.34f, 0.96f)
        for (i in 0 until 8) {
            val px = snap.cx + (i - 3.5f) * w * 0.12f + sin(t * 9f + i * 1.3f) * 12f * d
            val py = snap.cy + h * 0.3f - wisps * h * (0.9f + (i % 3) * 0.35f)
            AnimeFx.flame(canvas, px, py, 10f * d, (36f + i % 3 * 10f) * d, if (i % 2 == 0) jade else ghost,
                (170 * (1f - fade) * (1f - wisps * 0.4f)).toInt().coerceIn(0, 170), seed = i * 1.9f + t * 4f)
        }
        // green seam glint
        val glint = 1f - CutDraw.seg(t, 0.3f, 0.62f)
        if (t > 0.26f && glint > 0f) {
            AnimeFx.slashLine(canvas, snap.cx - w * 0.7f, snap.cy + h * 0.3f, snap.cx + w * 0.7f, snap.cy - h * 0.3f, 5f * d, ghost, (240 * glint).toInt())
            AnimeFx.ring(canvas, snap.cx, snap.cy, w * (0.3f + (1f - glint) * 0.8f), jade, 5f * d * glint, (220 * glint).toInt(), 0.6f)
        }
    }
}

/** 10. Three air-pressure flicks crush the card into strips that are blown away by white shock rings. */
private class AirFlick(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1000, a, s, act, fin, actionAt = 0.28f) {
    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val mint = 0xFF99F6E4.toInt()
        val white = 0xFFFFFFFF.toInt()
        val flicks = floatArrayOf(0.02f, 0.1f, 0.18f)
        val blow = CutDraw.easeOut(CutDraw.seg(t, 0.28f, 0.94f))
        val fade = CutDraw.seg(t, 0.76f, 1f)
        val alpha = (255 * (1f - fade)).toInt().coerceIn(0, 255)
        val w = snap.width
        val h = snap.height
        // three sharp pressure flicks
        for (i in 0 until 3) {
            val p = CutDraw.seg(t, flicks[i], flicks[i] + 0.14f)
            if (p <= 0f) continue
            val yy = snap.cy - h * 0.25f + i * h * 0.25f
            val x1 = snap.cx - w * 0.9f
            val x2 = CutDraw.lerp(x1, snap.cx + w * 0.9f, p)
            AnimeFx.slashLine(canvas, x1, yy, x2, yy, 5f * d, mint, (230 * (1f - blow * 0.7f)).toInt())
            val rip = 1f - CutDraw.seg(t, flicks[i] + 0.08f, flicks[i] + 0.42f)
            if (rip > 0f) {
                AnimeFx.glowOval(canvas, x2, yy, 60f * d * rip, 18f * d * rip, mint, (170 * rip).toInt())
            }
        }
        // card strips blown sideways and up
        for (i in 0 until 5) {
            val dir = if (i % 2 == 0) -1f else 1f
            val out = blow * w * (0.7f + (i % 3) * 0.2f)
            val up = blow * blow * h * (0.5f + (i % 3) * 0.28f)
            drawCardPiece(
                canvas, hStrip(w, h, i, 5),
                snap.cx + dir * out, snap.cy - up,
                rot = dir * blow * (30f + i * 11f), alpha = alpha
            )
        }
        // white air shock rings expanding
        val ring = CutDraw.seg(t, 0.26f, 0.82f)
        if (ring > 0f && ring < 1f) {
            for (i in 0 until 3) {
                AnimeFx.ring(canvas, snap.cx, snap.cy, w * (0.3f + ring * (0.7f + i * 0.25f)), white, (5f - i) * d * (1f - ring), (200 * (1f - ring)).toInt(), 0.55f)
            }
            AnimeFx.sparks(canvas, snap.cx, snap.cy, 20, w * 1.0f * ring, mint, (220 * (1f - ring)).toInt(), seed = 17f)
        }
    }
}

/** 11. A blazing fire arc cleaves the card; both halves burn and drop trailing embers. */
private class FlameArc(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1150, a, s, act, fin, actionAt = 0.3f) {
    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val orange = 0xFFF97316.toInt()
        val yellow = 0xFFFDE047.toInt()
        val red = 0xFFB91C1C.toInt()
        val sweep = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.36f))
        val fall = CutDraw.easeIn(CutDraw.seg(t, 0.36f, 0.95f))
        val fade = CutDraw.seg(t, 0.76f, 1f)
        val alpha = (255 * (1f - fade)).toInt().coerceIn(0, 255)
        val w = snap.width
        val h = snap.height
        // blazing crescent arc sweeping from upper-left to lower-right
        val arcR = w * 0.85f
        if (sweep > 0.02f) {
            val cx = snap.cx - w * 0.35f
            val cy = snap.cy + h * 0.35f
            AnimeFx.slashArc(canvas, cx, cy, arcR, -110f, 95f * sweep, 14f * d, red, (200 * (1f - fade)).toInt().coerceIn(0, 200))
            AnimeFx.slashArc(canvas, cx, cy, arcR, -110f, 95f * sweep, 8f * d, orange, (240 * (1f - fade)).toInt().coerceIn(0, 240))
            AnimeFx.slashArc(canvas, cx, cy, arcR * 0.98f, -110f, 95f * sweep, 3f * d, yellow, (250 * (1f - fade)).toInt().coerceIn(0, 250))
            // flames flaring along the arc
            for (i in 0 until 7) {
                val ang = srad(-110f + 95f * sweep * (i + 0.5f) / 7f)
                val fx = cx + cos(ang) * arcR
                val fy = cy + sin(ang) * arcR
                AnimeFx.flame(canvas, fx, fy, 16f * d, (44f + (i % 3) * 16f) * d, if (i % 2 == 0) orange else yellow,
                    (190 * (1f - fade)).toInt().coerceIn(0, 190), seed = i * 2.3f + t * 8f)
            }
        }
        // split halves drop while burning
        val sep = fall * w * 0.36f
        val drop = fall * fall * h * 1.15f
        drawCardPiece(canvas, cutHalf(w, h, 35f, true), snap.cx - sep * 0.6f, snap.cy + sep * 0.3f + drop, rot = -fall * 26f, alpha = alpha)
        drawCardPiece(canvas, cutHalf(w, h, 35f, false), snap.cx + sep * 0.6f, snap.cy - sep * 0.3f + drop * 1.1f, rot = fall * 30f, alpha = alpha)
        // embers rising from both halves
        AnimeFx.embers(canvas, snap.cx, snap.cy, 26, w * 1.0f, CutDraw.seg(t, 0.3f, 1f), orange, (220 * (1f - fade)).toInt(), seed = 21f)
        AnimeFx.embers(canvas, snap.cx, snap.cy - 20f * d, 14, w * 0.7f, CutDraw.seg(t, 0.36f, 1f), yellow, (220 * (1f - fade)).toInt(), seed = 29f)
        // heat glow flash
        val fl = 1f - CutDraw.seg(t, 0.24f, 0.5f)
        if (t > 0.22f && fl > 0f) {
            AnimeFx.glow(canvas, snap.cx, snap.cy, w * (0.6f + (1f - fl) * 0.5f), orange, (180 * fl).toInt())
            AnimeFx.ring(canvas, snap.cx, snap.cy, w * (0.3f + (1f - fl) * 0.8f), yellow, 6f * d * fl, (230 * fl).toInt(), 0.7f)
        }
    }
}

/** 12. Golden light spears rain down in a fan, pinning and slicing the card into seven strips of light. */
private class LightSpears(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1150, a, s, act, fin, actionAt = 0.36f) {
    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val gold = 0xFFFACC15.toInt()
        val pale = 0xFFFEF9C3.toInt()
        val rain = CutDraw.easeIn(CutDraw.seg(t, 0f, 0.38f))
        val fall = CutDraw.easeIn(CutDraw.seg(t, 0.36f, 0.94f))
        val fade = CutDraw.seg(t, 0.76f, 1f)
        val alpha = (255 * (1f - fade)).toInt().coerceIn(0, 255)
        val w = snap.width
        val h = snap.height
        // seven spears fan toward the card from above
        for (i in 0 until 7) {
            val spread = (i - 3) / 3f
            val targetX = snap.cx + spread * w * 0.75f
            val targetY = snap.cy + spread * h * 0.35f
            val startX = targetX + spread * w * 0.5f
            val startY = -h * 1.6f
            val p = CutDraw.seg(t, i * 0.025f, 0.36f + i * 0.01f)
            if (p <= 0f) continue
            val ex = CutDraw.lerp(startX, targetX, rain.coerceAtMost(p))
            val ey = CutDraw.lerp(startY, targetY, rain.coerceAtMost(p))
            AnimeFx.beam(canvas, startX, startY, ex, ey, 5f * d, 0xFFFFFFFF.toInt(), gold, (235 * (1f - fade)).toInt())
            // spear tip diamond
            val tip = Path()
            tip.moveTo(ex - 12f * d, ey - 16f * d)
            tip.lineTo(ex + 12f * d, ey - 16f * d)
            tip.lineTo(ex, ey + 12f * d)
            tip.close()
            canvas.drawPath(tip, CutDraw.fill(pale, (250 * (1f - fade)).toInt().coerceIn(0, 250)))
        }
        // card cut into seven vertical strips
        for (i in 0 until 7) {
            val spread = (i - 3) / 3f
            val offX = spread * w * 0.4f + spread * fall * w * 0.5f
            val offY = fall * fall * h * (0.7f + (i % 3) * 0.3f) + spread * fall * h * 0.3f
            drawCardPiece(
                canvas, Path().apply { addRect(-w / 2f + w * i / 7f, -h / 2f, -w / 2f + w * (i + 1) / 7f, h / 2f, Path.Direction.CW) },
                snap.cx + offX, snap.cy + offY,
                rot = spread * fall * 40f, alpha = alpha
            )
        }
        // golden burst at impact
        val burst = CutDraw.seg(t, 0.3f, 0.8f)
        if (burst > 0f && burst < 1f) {
            AnimeFx.glow(canvas, snap.cx, snap.cy, w * (0.5f + burst * 0.8f), gold, (200 * (1f - burst)).toInt())
            AnimeFx.ring(canvas, snap.cx, snap.cy, w * (0.3f + burst * 0.9f), pale, 6f * d * (1f - burst), (230 * (1f - burst)).toInt(), 0.65f)
            AnimeFx.sparks(canvas, snap.cx, snap.cy, 24, w * 1.0f * burst, gold, (230 * (1f - burst)).toInt(), seed = 31f)
            AnimeFx.speedLines(canvas, snap.cx, snap.cy, w * 0.45f, w * (0.9f + burst * 0.4f), 20, gold, (180 * (1f - burst)).toInt(), phase = t)
        }
        // bright pillar flash down the middle
        val pillar = 1f - CutDraw.seg(t, 0.34f, 0.56f)
        if (t > 0.32f && pillar > 0f) {
            AnimeFx.flash(canvas, pale, (120 * pillar * pillar).toInt())
            canvas.drawRect(snap.cx - 3f * d, 0f, snap.cx + 3f * d, canvas.height.toFloat(), CutDraw.fill(0xFFFFFFFF.toInt(), (180 * pillar).toInt()))
        }
    }
}
