package com.clonew50.ytdl.util.cutscene

import android.app.Activity
import android.graphics.Canvas
import android.graphics.Path
import android.graphics.RectF
import com.clonew50.ytdl.util.cutscene.CutSceneFx.Snapshot

/**
 * Large scenes for multi-item deletions, played over the whole list area
 * instead of a single card.
 */
object AreaScenes {
    const val count = 3

    fun create(index: Int, activity: Activity, snap: Snapshot, action: () -> Unit, onFinished: () -> Unit): CardSceneEffect =
        when (index) {
            0 -> KaijuStomp(activity, snap, action, onFinished)
            1 -> BlackHoleCollapse(activity, snap, action, onFinished)
            else -> OrbitalGrid(activity, snap, action, onFinished)
        }
}

/** 0. A colossal mech foot slams onto the list: shockwave, cracks and the list is flattened. */
internal class KaijuStomp(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1250, a, s, act, fin, actionAt = 0.42f) {

    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val slam = CutDraw.easeIn(CutDraw.seg(t, 0f, 0.34f))
        val flat = CutDraw.seg(t, 0.34f, 0.8f)
        val fade = CutDraw.seg(t, 0.72f, 1f)
        val shakeX = kotlin.math.sin(t * 90f) * 10f * d * (1f - CutDraw.seg(t, 0.34f, 0.6f))
        val shakeY = kotlin.math.cos(t * 70f) * 6f * d * (1f - CutDraw.seg(t, 0.34f, 0.6f))

        // list area gets crushed downward and squashes away
        val scaleY = 1f - flat * 0.96f + (1f - CutDraw.easeOut(CutDraw.seg(t, 0.34f, 0.42f))) * 0.04f
        val alpha = (255 * (1f - fade)).toInt().coerceIn(0, 255)
        canvas.save()
        canvas.translate(shakeX, shakeY + flat * snap.height * 0.25f)
        canvas.translate(snap.cx, snap.cy + snap.height * 0.5f)
        canvas.scale(1f + flat * 0.06f, scaleY.coerceAtLeast(0.02f))
        canvas.translate(-snap.cx, -(snap.cy + snap.height * 0.5f))
        drawCard(canvas, snap.cx, snap.cy, alpha = alpha)
        canvas.restore()

        // barrier ring spreading across the floor
        val shock = CutDraw.seg(t, 0.34f, 0.78f)
        if (shock > 0f && shock < 1f) {
            val r = snap.width * (0.25f + shock * 0.9f)
            val cy = snap.cy + snap.height * 0.38f
            val ring = CutDraw.stroke(0xFFFFB020.toInt(), (8f * (1f - shock)) * d)
            ring.alpha = (220 * (1f - shock)).toInt()
            canvas.drawOval(RectF(snap.cx - r, cy - r * 0.22f, snap.cx + r, cy + r * 0.22f), ring)
            for (i in 0 until 9) {
                val ang = Math.toRadians((i * 20f + 10f).toDouble())
                val len = r * (0.5f + (i % 2) * 0.3f)
                val dir = if (kotlin.math.cos(ang) >= 0) 1f else -1f
                canvas.drawLine(snap.cx, cy, snap.cx + dir * len, cy + kotlin.math.sin(ang).toFloat() * len * 0.12f,
                    CutDraw.stroke(0xFFFFD166.toInt(), 3f * d).also { it.alpha = (200 * (1f - shock)).toInt() })
            }
        }

        // giant mech foot descending from above
        if (t < 0.72f) {
            val footY = CutDraw.lerp(-snap.height * 0.8f, snap.cy + snap.height * 0.34f, slam)
            val lift = if (t > 0.46f) CutDraw.easeIn(CutDraw.seg(t, 0.46f, 0.72f)) else 0f
            val y = footY - lift * (snap.height + 300f)
            val out = 1f - CutDraw.seg(t, 0.64f, 0.72f)
            val steel = 0xFF3A4250.toInt()
            val edge = 0xFF5E6A7D.toInt()
            canvas.save()
            canvas.translate(snap.cx + shakeX, y)
            // lower leg column rising out of frame
            canvas.drawRect(-snap.width * 0.13f, -snap.height * 2.5f, snap.width * 0.13f, -snap.height * 0.1f,
                CutDraw.fill(steel, (255 * out).toInt().coerceIn(0, 255)))
            for (i in 0 until 4) {
                canvas.drawRect(-snap.width * 0.13f, -snap.height * (0.5f + i * 0.5f), snap.width * 0.13f, -snap.height * (0.47f + i * 0.5f),
                    CutDraw.fill(edge, (230 * out).toInt().coerceIn(0, 230)))
            }
            // foot pad
            canvas.drawRoundRect(RectF(-snap.width * 0.36f, -snap.height * 0.14f, snap.width * 0.36f, snap.height * 0.12f),
                14f * d, 14f * d, CutDraw.fill(steel, (255 * out).toInt().coerceIn(0, 255)))
            canvas.drawRoundRect(RectF(-snap.width * 0.36f, -snap.height * 0.14f, snap.width * 0.36f, snap.height * 0.12f),
                14f * d, 14f * d, CutDraw.stroke(edge, 4f * d).also { it.alpha = (255 * out).toInt().coerceIn(0, 255) })
            // hazard strip + toe claws
            for (i in 0 until 7) {
                val x = -snap.width * 0.32f + i * snap.width * 0.1f
                canvas.drawRect(x, snap.height * 0.03f, x + snap.width * 0.05f, snap.height * 0.1f,
                    CutDraw.fill(0xFFFFC233.toInt(), (220 * out).toInt().coerceIn(0, 220)))
            }
            for (i in -2..2) {
                val tx = i * snap.width * 0.15f
                val claw = Path()
                claw.moveTo(tx - 16f * d, snap.height * 0.12f)
                claw.lineTo(tx, snap.height * 0.12f + 26f * d)
                claw.lineTo(tx + 16f * d, snap.height * 0.12f)
                claw.close()
                canvas.drawPath(claw, CutDraw.fill(0xFFDDE5F0.toInt(), (255 * out).toInt().coerceIn(0, 255)))
            }
            canvas.restore()
        }

        // dust plumes at the corners
        val dust = CutDraw.seg(t, 0.34f, 0.95f)
        if (dust > 0f && dust < 1f) {
            for (i in 0 until 10) {
                val side = if (i % 2 == 0) -1f else 1f
                val px = snap.cx + side * (snap.width * 0.28f + dust * snap.width * (0.25f + (i % 3) * 0.08f))
                val py = snap.cy + snap.height * (0.28f - dust * 0.18f * ((i % 4) / 3f))
                canvas.drawCircle(px, py, (14f + (i % 3) * 8f) * d * (1f - dust * 0.4f),
                    CutDraw.fill(0xFFB8A58A.toInt(), (160 * (1f - dust) * 1.6f).toInt().coerceIn(0, 160)))
            }
        }
    }
}

/** 1. A black hole tears open in the middle of the list; everything spirals in and vanishes. */
internal class BlackHoleCollapse(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1300, a, s, act, fin, actionAt = 0.55f) {

    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val open = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.3f))
        val suck = CutDraw.easeIn(CutDraw.seg(t, 0.25f, 0.86f))
        val collapse = CutDraw.easeIn(CutDraw.seg(t, 0.86f, 1f))
        val cx = snap.cx
        val cy = snap.cy
        val coreR = snap.width * 0.2f * open * (1f - collapse)

        // accretion disk swirling around the hole
        if (open > 0f) {
            for (i in 0 until 3) {
                val rr = snap.width * (0.24f + i * 0.09f) * open * (1f - collapse * 0.8f)
                val p = CutDraw.stroke(if (i == 0) 0xFFB36BFF.toInt() else 0xFFFF8A3D.toInt(), (6f - i * 1.4f) * d)
                p.alpha = ((220 - i * 40) * open * (1f - collapse)).toInt().coerceIn(0, 220)
                val start = t * (420f + i * 130f) + i * 60f
                canvas.drawArc(RectF(cx - rr, cy - rr * 0.5f, cx + rr, cy + rr * 0.5f), start, 110f, false, p)
                canvas.drawArc(RectF(cx - rr, cy - rr * 0.5f, cx + rr, cy + rr * 0.5f), start + 180f, 70f, false, p)
            }
        }

        // list snapshot spirals into the core, shrinking and spinning
        val scale = 1f - suck * 0.94f
        val alpha = (255 * (1f - CutDraw.seg(t, 0.66f, 0.92f))).toInt().coerceIn(0, 255)
        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(suck * 560f)
        canvas.scale(scale, scale)
        drawCard(canvas, 0f, 0f, alpha = alpha)
        canvas.restore()

        // dark core with bright rim
        if (coreR > 0.5f) {
            canvas.drawCircle(cx, cy, coreR, CutDraw.fill(0xFF050208.toInt(), 250))
            canvas.drawCircle(cx, cy, coreR * 0.82f, CutDraw.fill(0xFF1A0730.toInt(), 200))
            canvas.drawCircle(cx, cy, coreR, CutDraw.stroke(0xFFC48BFF.toInt(), 3f * d).also { it.alpha = (240 * (1f - collapse * 0.5f)).toInt().coerceIn(0, 240) })
        }
        // collapse flash
        if (collapse > 0f) {
            val fl = 1f - collapse
            canvas.drawCircle(cx, cy, snap.width * 0.4f * collapse, CutDraw.fill(0xFFFFFFFF.toInt(), (230 * fl).toInt().coerceIn(0, 230)))
            val ringR = snap.width * 0.5f * collapse
            canvas.drawCircle(cx, cy, ringR, CutDraw.stroke(0xFFD4A8FF.toInt(), (5f * fl) * d).also { it.alpha = (220 * fl).toInt() })
        }
        // debris streaking inward
        if (suck > 0f && suck < 1f) {
            for (i in 0 until 16) {
                val ang = Math.toRadians(i * 22.5 + t * 180f.toDouble())
                val dist = (0.18f + 0.6f * ((1f - suck) * (0.5f + (i % 3) * 0.22f))) * snap.width
                val px = cx + kotlin.math.cos(ang).toFloat() * dist
                val py = cy + kotlin.math.sin(ang).toFloat() * dist * 0.8f
                val tail = dist * 0.16f
                canvas.drawLine(px, py, px + kotlin.math.cos(ang + 0.25f).toFloat() * tail, py + kotlin.math.sin(ang + 0.25f).toFloat() * tail * 0.8f,
                    CutDraw.stroke(0xFFE8D0FF.toInt(), 2.4f * d).also { it.alpha = (200 * open * (1f - collapse)).toInt().coerceIn(0, 200) })
            }
        }
    }
}

/** 2. An orbital laser grid sweeps down the list, cutting it into rows that drop away. */
internal class OrbitalGrid(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1200, a, s, act, fin, actionAt = 0.44f) {

    private val rows = 4

    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val sweep = CutDraw.easeInOut(CutDraw.seg(t, 0.04f, 0.5f))
        val fall = CutDraw.easeIn(CutDraw.seg(t, 0.42f, 0.94f))
        val fade = CutDraw.seg(t, 0.78f, 1f)
        val w = snap.width
        val h = snap.height
        val cutY = CutDraw.lerp(snap.cy - h / 2f, snap.cy + h / 2f, sweep)
        val alpha = (255 * (1f - fade)).toInt().coerceIn(0, 255)

        // rows below the cut line remain attached, rows above the line drop away
        for (i in 0 until rows) {
            val y1 = -h / 2f + (i.toFloat() / rows) * h
            val y2 = -h / 2f + ((i + 1).toFloat() / rows) * h
            val rowPath = Path().apply { addRect(RectF(-w / 2f, y1, w / 2f, y2), Path.Direction.CW) }
            val rowTop = snap.cy + y1
            val delay = (1f - i / rows.toFloat()) * 0.16f
            val local = CutDraw.easeIn(CutDraw.seg(t, 0.4f + delay, 0.94f))
            val cutDone = rowTop + (y2 - y1) <= cutY + 2f
            val drop = if (cutDone) local * local * h * 1.1f else 0f
            val rot = if (cutDone) (if (i % 2 == 0) -1f else 1f) * local * 14f else 0f
            drawCardPiece(
                canvas, rowPath,
                snap.cx + (if (cutDone) (if (i % 2 == 0) -1f else 1f) * local * 22f * d else 0f),
                snap.cy + (y1 + y2) / 2f + drop,
                rot = rot,
                alpha = if (cutDone) (alpha * (1f - local * 0.75f)).toInt().coerceIn(0, 255) else 255
            )
        }

        // three parallel laser beams sweep downward like a scanner
        if (sweep < 1f || t < 0.62f) {
            val out = if (t > 0.5f) 1f - CutDraw.seg(t, 0.5f, 0.62f) else 1f
            val beamY = cutY
            canvas.drawRect(snap.cx - w / 2f, beamY - 11f * d, snap.cx + w / 2f, beamY + 11f * d,
                CutDraw.fill(0xFFFF3355.toInt(), (110 * out).toInt().coerceIn(0, 110)))
            canvas.drawRect(snap.cx - w / 2f, beamY - 3.5f * d, snap.cx + w / 2f, beamY + 3.5f * d,
                CutDraw.fill(0xFFFFFFFF.toInt(), (250 * out).toInt().coerceIn(0, 250)))
            // emitter nodes at both sides
            for (side in intArrayOf(-1, 1)) {
                val ex = snap.cx + side * (w / 2f + 6f * d)
                canvas.drawRoundRect(RectF(ex - 7f * d, beamY - 24f * d, ex + 7f * d, beamY + 24f * d), 5f * d, 5f * d,
                    CutDraw.fill(0xFF2B2F3A.toInt(), (255 * out).toInt().coerceIn(0, 255)))
                canvas.drawCircle(ex, beamY, 5f * d, CutDraw.fill(0xFF35C8FF.toInt(), (255 * out).toInt().coerceIn(0, 255)))
            }
            // sparks dropping from the cut
            for (i in 0 until 12) {
                val px = snap.cx - w / 2f + (i / 12f) * w
                val py = beamY + ((t * 3.2f + i * 0.13f) % 1f) * 46f * d
                canvas.drawCircle(px, py, (2f + (i % 2)) * d, CutDraw.fill(0xFFFFC26B.toInt(), (200 * out * (1f - (py - beamY) / (46f * d))).toInt().coerceIn(0, 200)))
            }
        }

        // targeting brackets prowl around the area border
        val scan = CutDraw.seg(t, 0f, 0.06f)
        if (scan > 0f && t < 0.4f) {
            val p = CutDraw.stroke(0xFF35C8FF.toInt(), 2.5f * d).also { it.alpha = 200 }
            val br = 26f * d
            val l = snap.cx - w / 2f
            val r = snap.cx + w / 2f
            val tp = snap.cy - h / 2f
            val bt = snap.cy + h / 2f
            canvas.drawLine(l, tp, l + br, tp, p); canvas.drawLine(l, tp, l, tp + br, p)
            canvas.drawLine(r, tp, r - br, tp, p); canvas.drawLine(r, tp, r, tp + br, p)
            canvas.drawLine(l, bt, l + br, bt, p); canvas.drawLine(l, bt, l, bt - br, p)
            canvas.drawLine(r, bt, r - br, bt, p); canvas.drawLine(r, bt, r, bt - br, p)
        }
    }
}
