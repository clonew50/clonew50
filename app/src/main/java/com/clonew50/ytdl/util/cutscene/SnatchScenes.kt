package com.clonew50.ytdl.util.cutscene

import android.app.Activity
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.clonew50.ytdl.util.cutscene.CutSceneFx.Snapshot

/**
 * Snatch scenes: a monster, machine or force grabs the captured card and drags
 * it off the screen. Every variant has a completely different attacker,
 * direction and visual language.
 */
object SnatchScenes {
    const val count = 8

    fun create(index: Int, activity: Activity, snap: Snapshot, action: () -> Unit, onFinished: () -> Unit): CardSceneEffect =
        when (index) {
            0 -> KrakenAbyss(activity, snap, action, onFinished)
            1 -> DireWolfSwipe(activity, snap, action, onFinished)
            2 -> WraithVortex(activity, snap, action, onFinished)
            3 -> UfoAbduction(activity, snap, action, onFinished)
            4 -> SpiderYank(activity, snap, action, onFinished)
            5 -> RexChomp(activity, snap, action, onFinished)
            6 -> TidalWave(activity, snap, action, onFinished)
            else -> MechaCrane(activity, snap, action, onFinished)
        }
}

/** 1. Giant tentacles burst from the depths, wrap the card and drag it into a swirling abyss. */
private class KrakenAbyss(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1300, a, s, act, fin, actionAt = 0.46f) {

    private val dark = 0xFF2A1147.toInt()
    private val mid = 0xFF5A2A8C.toInt()
    private val glow = 0xFFB36BFF.toInt()

    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val W = canvas.width.toFloat()
        val H = canvas.height.toFloat()
        val grow = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.32f))
        val wrap = CutDraw.seg(t, 0.28f, 0.46f)
        val drag = CutDraw.easeIn(CutDraw.seg(t, 0.46f, 0.88f))
        val fade = CutDraw.seg(t, 0.84f, 1f)

        // abyss glow opening at the bottom of the list
        if (drag > 0f) {
            val rx = snap.width * (0.55f + drag * 0.55f)
            val ry = snap.height * (0.16f + drag * 0.12f)
            val cx = snap.cx
            val cy = H + 20f - ry
            val p = CutDraw.fill(0xFF0B0416.toInt(), (200 * drag * (1f - fade)).toInt())
            canvas.drawOval(RectF(cx - rx, cy - ry, cx + rx, cy + ry), p)
            for (i in 0 until 3) {
                val rr = rx * (0.3f + 0.25f * i) * (0.7f + 0.3f * drag)
                val ring = CutDraw.stroke(glow, 3f * d)
                ring.alpha = (110 * drag * (1f - fade)).toInt()
                canvas.drawArc(RectF(cx - rr, cy - ry * 0.5f, cx + rr, cy + ry * 0.5f), 180f + i * 40f + drag * 260f, 150f, false, ring)
            }
        }

        // tentacles reaching up from below
        val offsets = floatArrayOf(-0.62f, -0.34f, 0.05f, 0.38f, 0.66f, -0.1f)
        for (i in offsets.indices) {
            val side = offsets[i]
            val x0 = snap.cx + side * snap.width * 0.9f
            val wave = kotlin.math.sin(t * 9f + i * 1.7f) * 18f * d
            val reach = CutDraw.lerp(H + 60f, snap.cy + snap.height * 0.35f, grow)
            val tipX = snap.cx + side * snap.width * 0.42f * (1f - wrap * 0.5f)
            val tipY = CutDraw.lerp(reach, snap.cy + snap.height * 0.45f, wrap) + drag * drag * (H - snap.cy + 280f)
            val cx1 = x0 + side * 90f * d + wave
            val cy1 = CutDraw.lerp(H, tipY, 0.55f)
            val path = Path()
            path.moveTo(x0, H + 80f)
            path.quadTo(cx1, cy1, tipX, tipY)
            val wBase = (34f - drag * 10f) * d
            val st = CutDraw.stroke(dark, wBase)
            canvas.drawPath(path, st)
            val hi = CutDraw.stroke(mid, wBase * 0.55f)
            canvas.drawPath(path, hi)
            // suckers on the tip half
            val spots = 4
            for (k in 0..spots) {
                val f = 0.45f + k * 0.13f
                val u = 1f - f
                val sx = u * u * x0 + 2 * u * f * cx1 + f * f * tipX
                val sy = u * u * (H + 80f) + 2 * u * f * cy1 + f * f * tipY
                canvas.drawCircle(sx, sy, (5.5f - k * 0.7f) * d, CutDraw.fill(glow, (150 + 90 * grow).toInt() * (1f - fade * 0.7f).toInt()))
            }
            canvas.drawCircle(tipX, tipY, 9f * d * grow, CutDraw.fill(glow, (200 * (1f - fade)).toInt()))
        }

        // the card being pulled down
        val cy = snap.cy + drag * (H - snap.cy + 260f)
        val rot = drag * 32f + kotlin.math.sin(t * 20f) * 3f * wrap
        val scale = 1f - drag * 0.35f
        val alpha = (255 * (1f - fade)).toInt().coerceIn(0, 255)
        drawCard(canvas, snap.cx, cy, rot, scale, alpha)

        // bubbles racing upward
        if (drag > 0.05f) {
            for (i in 0 until 10) {
                val seed = i * 1.31f
                val bx = snap.cx + kotlin.math.sin(seed * 5f) * snap.width * 0.5f
                val by = H - ((t * 1.9f + i * 0.13f) % 1f) * H * 0.42f
                val r = (3f + (i % 3) * 2.5f) * d
                canvas.drawCircle(bx, by, r, CutDraw.stroke(glow, 2f * d).also { it.alpha = (140 * drag).toInt() })
            }
        }
    }
}

/** 2. A giant clawed paw slashes from the left and swats the card off the right edge. */
private class DireWolfSwipe(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1050, a, s, act, fin, actionAt = 0.3f) {

    private val fur = 0xFF2E2A33.toInt()
    private val clawCol = 0xFFE8E1D5.toInt()
    private val slashRed = 0xFFFF3355.toInt()

    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val W = canvas.width.toFloat()
        val H = canvas.height.toFloat()

        // enter: paw sweeps in from the left
        val swing = CutDraw.easeInOut(CutDraw.seg(t, 0f, 0.3f))
        val carry = CutDraw.easeIn(CutDraw.seg(t, 0.3f, 0.82f))
        val exitFade = CutDraw.seg(t, 0.78f, 1f)
        val pawX = CutDraw.lerp(-snap.width * 0.9f, snap.cx - snap.width * 0.18f, swing)
        val pawY = snap.cy + kotlin.math.sin(t * 16f) * 10f * d

        // three glowing claw slashes cut across before the hit
        val sl = CutDraw.seg(t, 0.14f, 0.36f)
        if (sl > 0f && exitFade < 1f) {
            for (i in -1..1) {
                val p = CutDraw.stroke(slashRed, (5f - i * 0.6f) * d)
                p.alpha = ((255 - exitFade * 255) * CutDraw.easeOut(CutDraw.seg(t, 0.14f, 0.2f))).toInt().coerceIn(0, 255)
                val off = i * 26f * d
                val len = snap.width * 0.95f
                val x1 = snap.cx - len / 2f + CutDraw.lerp(0f, len, sl) - len / 2f
                canvas.drawLine(x1, snap.cy - snap.height * 0.4f + off, x1 + len * 0.55f, snap.cy + snap.height * 0.3f + off, p)
            }
        }

        // card gets swatted away spinning
        val dx = carry * (W - snap.cx + snap.width)
        drawCard(
            canvas,
            snap.cx + dx,
            snap.cy - carry * snap.height * 0.35f,
            rot = carry * 460f + swing * 12f,
            scale = 1f - carry * 0.25f,
            alpha = (255 * (1f - exitFade * 0.8f)).toInt().coerceIn(0, 255)
        )

        // the paw: forearm + palm + four hooked claws
        val px = pawX + carry * (W + snap.width)
        val rot = 24f * swing + carry * 30f
        canvas.save()
        canvas.translate(px, pawY)
        canvas.rotate(rot)
        val arm = CutDraw.stroke(fur, snap.height * 0.52f)
        canvas.drawLine(-snap.width, 0f, -snap.width * 0.15f, 0f, arm)
        canvas.drawCircle(0f, 0f, snap.height * 0.42f, CutDraw.fill(fur))
        canvas.drawCircle(-snap.height * 0.05f, -snap.height * 0.12f, snap.height * 0.3f, CutDraw.fill(0xFF3B3641.toInt()))
        for (i in 0 until 4) {
            val cy = -snap.height * 0.36f + i * snap.height * 0.24f
            val claw = Path()
            claw.moveTo(snap.width * 0.1f, cy - 12f * d)
            claw.quadTo(snap.width * 0.42f, cy - 16f * d, snap.width * 0.36f, cy + 22f * d)
            claw.quadTo(snap.width * 0.23f, cy + 8f * d, snap.width * 0.1f, cy + 14f * d)
            claw.close()
            canvas.drawPath(claw, CutDraw.fill(clawCol))
        }
        canvas.restore()
    }
}

/** 3. A hooded wraith rises out of the floor fog, swallows the card and implodes into a void. */
private class WraithVortex(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1250, a, s, act, fin, actionAt = 0.42f) {

    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val H = canvas.height.toFloat()
        val rise = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.34f))
        val suck = CutDraw.easeIn(CutDraw.seg(t, 0.34f, 0.72f))
        val implode = CutDraw.easeOut(CutDraw.seg(t, 0.72f, 1f))

        // creeping fog along the bottom
        val fog = CutDraw.stroke(0xFF1B1622.toInt(), 90f * d).apply {
            alpha = (170 * CutDraw.seg(t, 0f, 0.2f) * (1f - CutDraw.seg(t, 0.72f, 1f))).toInt().coerceIn(0, 255)
        }
        for (i in 0..4) {
            val fx = (i / 4f) * canvas.width + kotlin.math.sin(t * 6f + i) * 30f * d
            canvas.drawLine(fx - 80f * d, H - 40f * d, fx + 80f * d, H - 40f * d, fog)
        }

        // card drawn first, then the dark consumes it
        if (suck < 0.98f) {
            val scale = 1f - suck * 0.92f
            val cx = snap.cx
            val cy = snap.cy - suck * snap.height * 0.25f
            drawCard(canvas, cx, cy, rot = suck * 720f, scale = scale, alpha = (255 * (1f - suck * 0.7f)).toInt().coerceIn(0, 255))
        }

        val orbCx = snap.cx
        val orbCy = snap.cy - snap.height * 0.22f
        val orbR = snap.width * 0.5f * CutDraw.lerp(0.2f, 1.1f, CutDraw.easeOut(CutDraw.seg(t, 0.12f, 0.5f)))
        if (implode <= 0f) {
            // dark mist hands wrapping the card
            for (i in 0 until 6) {
                val ang = i * 60f + t * 160f
                val rad = CutDraw.lerp(orbR * 1.4f, orbR * 0.5f, suck)
                val a = Math.toRadians(ang.toDouble())
                val x = orbCx + kotlin.math.cos(a).toFloat() * rad
                val y = orbCy + kotlin.math.sin(a).toFloat() * rad * 0.65f
                canvas.drawCircle(x, y, orbR * 0.34f, CutDraw.fill(0xFF120D1C.toInt(), (210 * CutDraw.seg(t, 0.05f, 0.3f)).toInt().coerceIn(0, 255)))
            }
        }
        // void core grows then collapses with a shock ring
        val coreR = orbR * 0.72f * (1f - implode)
        if (coreR > 0.5f) {
            canvas.drawCircle(orbCx, orbCy, coreR, CutDraw.fill(0xFF06030B.toInt(), 240))
            canvas.drawCircle(orbCx, orbCy, coreR * 0.72f, CutDraw.fill(0xFF3A1660.toInt(), 180))
            canvas.drawCircle(orbCx, orbCy, coreR * 0.35f, CutDraw.fill(0xFFB36BFF.toInt(), 210))
        }
        if (implode > 0f) {
            val ringR = orbR * 1.6f * implode
            val ring = CutDraw.stroke(0xFF9C4DFF.toInt(), (6f - implode * 4f) * d)
            ring.alpha = (230 * (1f - implode)).toInt().coerceIn(0, 255)
            canvas.drawCircle(orbCx, orbCy, ringR, ring)
            for (i in 0 until 10) {
                val ang = i * 36.0
                val a = Math.toRadians(ang)
                val r1 = ringR * 0.8f
                val r2 = ringR * 1.35f
                canvas.drawLine(
                    orbCx + kotlin.math.cos(a).toFloat() * r1, orbCy + kotlin.math.sin(a).toFloat() * r1,
                    orbCx + kotlin.math.cos(a).toFloat() * r2, orbCy + kotlin.math.sin(a).toFloat() * r2,
                    CutDraw.stroke(0xFFD4A8FF.toInt(), 3f * d).also { it.alpha = (200 * (1f - implode)).toInt() }
                )
            }
        }
    }
}

/** 4. A flying saucer descends, locks a tractor beam on the card and beams it up. */
private class UfoAbduction(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1350, a, s, act, fin, actionAt = 0.52f) {

    private val hull = 0xFF8E9AAF.toInt()
    private val hullDark = 0xFF4A566B.toInt()
    private val beam = 0xFF7CFFB2.toInt()

    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val down = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.28f))
        val beamOn = CutDraw.seg(t, 0.24f, 0.36f)
        val lift = CutDraw.easeIn(CutDraw.seg(t, 0.4f, 0.84f))
        val leave = CutDraw.easeIn(CutDraw.seg(t, 0.84f, 1f))

        val saucerY = CutDraw.lerp(-120f * d, snap.cy - snap.height * 1.15f - 90f * d, down) - leave * (snap.cy + 400f)
        val saucerX = snap.cx + leave * snap.width * 0.8f

        // tractor beam cone (narrow at saucer, wide at card)
        if (beamOn > 0f && leave < 1f) {
            val topW = snap.width * 0.28f
            val botW = snap.width * (0.6f + 0.25f * CutDraw.seg(t, 0.36f, 0.5f))
            val topY = saucerY + 26f * d
            val botY = snap.cy + snap.height * 0.45f
            val path = Path()
            path.moveTo(saucerX - topW, topY)
            path.lineTo(saucerX + topW, topY)
            path.lineTo(snap.cx + botW, botY)
            path.lineTo(snap.cx - botW, botY)
            path.close()
            canvas.drawPath(path, CutDraw.fill(beam, (70 * beamOn * (1f - leave)).toInt()))
            // horizontal scan lines inside the beam
            for (i in 0 until 5) {
                val yy = CutDraw.lerp(botY, topY, ((t * 1.6f + i * 0.2f) % 1f))
                val wAt = CutDraw.lerp(botW, topW, CutDraw.seg(yy, botY, topY))
                canvas.drawLine(snap.cx - wAt * 0.8f, yy, snap.cx + wAt * 0.8f, yy,
                    CutDraw.stroke(0xFFC8FFE0.toInt(), 2f * d).also { it.alpha = (140 * beamOn * (1f - leave)).toInt() })
            }
            val edge = CutDraw.stroke(beam, 2.5f * d).also { it.alpha = (160 * beamOn * (1f - leave)).toInt() }
            canvas.drawLine(saucerX - topW, topY, snap.cx - botW, botY, edge)
            canvas.drawLine(saucerX + topW, topY, snap.cx + botW, botY, edge)
        }

        // card levitates toward the saucer
        if (lift < 0.97f) {
            val targetY = saucerY + 30f * d
            drawCard(
                canvas,
                snap.cx + kotlin.math.sin(t * 7f) * 14f * d * lift,
                CutDraw.lerp(snap.cy, targetY, lift),
                rot = lift * 90f,
                scale = 1f - lift * 0.86f,
                alpha = (255 * (1f - CutDraw.seg(lift, 0.7f, 1f))).toInt().coerceIn(0, 255)
            )
        }

        // the saucer
        canvas.save()
        canvas.translate(saucerX, saucerY)
        canvas.rotate(kotlin.math.sin(t * 5f) * 3f * (1f - leave))
        val bodyW = snap.width * 0.62f
        val dome = RectF(-bodyW * 0.36f, -bodyW * 0.3f, bodyW * 0.36f, bodyW * 0.12f)
        canvas.drawArc(dome, 180f, 180f, true, CutDraw.fill(0xFFBFE8FF.toInt(), 225))
        canvas.drawOval(RectF(-bodyW, -bodyW * 0.1f, bodyW, bodyW * 0.2f), CutDraw.fill(hull))
        canvas.drawOval(RectF(-bodyW * 0.72f, -bodyW * 0.03f, bodyW * 0.72f, bodyW * 0.12f), CutDraw.fill(hullDark))
        for (i in -2..2) {
            val lx = i * bodyW * 0.33f
            val on = ((t * 12f).toInt() + i + 5) % 3 == 0
            canvas.drawCircle(lx, bodyW * 0.09f, 4.5f * d, CutDraw.fill(if (on) 0xFFFF4D6D.toInt() else 0xFFFFD166.toInt()))
        }
        canvas.restore()
    }
}

/** 5. A giant spider drops on a silk line, wraps the card and yanks it up into the dark. */
private class SpiderYank(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1200, a, s, act, fin, actionAt = 0.46f) {

    private val bodyCol = 0xFF1E1A24.toInt()
    private val legCol = 0xFF2D2736.toInt()
    private val silk = 0xFFE9E4F2.toInt()

    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val drop = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.26f))
        val wrap = CutDraw.seg(t, 0.24f, 0.44f)
        val yank = CutDraw.easeIn(CutDraw.seg(t, 0.46f, 0.9f))
        val fade = CutDraw.seg(t, 0.86f, 1f)

        val spiderY = CutDraw.lerp(-90f * d, snap.cy - snap.height * 0.62f, drop) - yank * (snap.cy + snap.height + 300f)
        val spiderX = snap.cx
        val cardY = snap.cy - yank * (snap.cy + snap.height * 1.4f + 200f)
        val cardRot = yank * 40f + kotlin.math.sin(t * 30f) * 4f * wrap

        // silk strand from the ceiling
        canvas.drawLine(spiderX, 0f, spiderX, spiderY - 14f * d,
            CutDraw.stroke(silk, 2.2f * d).also { it.alpha = (220 * (1f - fade)).toInt().coerceIn(0, 230) })

        // web cocoon strands start wrapping around card
        if (wrap > 0f) {
            for (i in 0 until 5) {
                val yy = cardY - snap.height * 0.4f + i * snap.height * 0.2f
                val p = CutDraw.stroke(silk, 3f * d)
                p.alpha = (200 * wrap * (1f - fade * 0.5f)).toInt().coerceIn(0, 200)
                val sway = kotlin.math.sin(t * 14f + i) * 8f * d
                canvas.drawLine(snap.cx - snap.width * 0.52f, yy + sway, snap.cx + snap.width * 0.52f, yy - sway, p)
            }
        }

        drawCard(canvas, spiderX, cardY, rot = cardRot, scale = 1f - yank * 0.3f,
            alpha = (255 * (1f - fade)).toInt().coerceIn(0, 255))

        // the spider, legs first
        canvas.save()
        canvas.translate(spiderX, spiderY)
        for (i in 0 until 8) {
            val side = if (i < 4) -1f else 1f
            val k = (i % 4) - 1.5f
            val spread = (1f - wrap * 0.35f) * (1f - yank * 0.2f)
            val kneeX = side * (snap.width * 0.24f + Math.abs(k) * 20f * d) * spread
            val kneeY = (-14f + Math.abs(k) * 9f) * d
            val tipX = side * (snap.width * 0.3f + Math.abs(k) * 30f * d) * spread
            val tipY = (snap.height * 0.55f - Math.abs(k) * 12f * d) * (0.7f + wrap * 0.3f)
            val leg = Path()
            leg.moveTo(0f, 0f)
            leg.quadTo(kneeX, kneeY - 26f * d, tipX, tipY)
            canvas.drawPath(leg, CutDraw.stroke(legCol, 5f * d))
            canvas.drawCircle(tipX, tipY, 3.2f * d, CutDraw.fill(silk, 200))
        }
        canvas.drawOval(RectF(-18f * d, -8f * d, 18f * d, 34f * d), CutDraw.fill(bodyCol))
        canvas.drawOval(RectF(-13f * d, -24f * d, 13f * d, 6f * d), CutDraw.fill(0xFF3A3344.toInt()))
        // rows of tiny red eyes
        for (i in 0..1) {
            for (j in 0..1) {
                canvas.drawCircle((-6f + i * 8f) * d, (-14f + j * 6f) * d, 2.6f * d, CutDraw.fill(0xFFFF3B3B.toInt()))
            }
        }
        canvas.restore()
    }
}

/** 6. T-Rex jaws crash in from the right, chomp the card and stomp away with it. */
private class RexChomp(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1150, a, s, act, fin, actionAt = 0.4f) {

    private val hide = 0xFF3F7D4E.toInt()
    private val hideDark = 0xFF2B5A37.toInt()
    private val teeth = 0xFFF4F0DC.toInt()

    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val W = canvas.width.toFloat()
        val enter = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.34f))
        val bite = CutDraw.seg(t, 0.34f, 0.44f)
        val chew = CutDraw.seg(t, 0.44f, 0.62f)
        val exit = CutDraw.easeIn(CutDraw.seg(t, 0.62f, 1f))

        val jawX = CutDraw.lerp(W + snap.width * 0.8f, snap.cx + snap.width * 0.4f, enter) + exit * (snap.width * 0.9f + W * 0.4f)
        val jawY = snap.cy + kotlin.math.sin(t * 26f) * 4f * d * chew
        val openH = CutDraw.lerp(snap.height * 0.62f, snap.height * 0.06f, CutDraw.easeIn(bite)) + kotlin.math.sin(chew * Math.PI.toFloat()).toFloat() * 14f * d

        // card is swallowed once the jaws close
        if (bite < 0.92f) {
            drawCard(canvas, snap.cx, snap.cy, rot = CutDraw.easeIn(bite) * -14f, alpha = (255 * (1f - bite)).toInt().coerceIn(0, 255))
        }

        canvas.save()
        canvas.translate(jawX, jawY)

        // upper jaw with teeth
        val upper = Path()
        upper.moveTo(snap.width * 1.1f, -openH * 0.55f)
        upper.lineTo(snap.width * 0.1f, -openH * 0.55f)
        upper.lineTo(-snap.width * 0.06f, -openH * 0.5f)
        upper.lineTo(-snap.width * 0.12f, -openH * 0.82f)
        upper.lineTo(snap.width * 1.1f, -snap.height * 0.85f)
        upper.close()
        canvas.drawPath(upper, CutDraw.fill(hide))
        for (i in 0 until 6) {
            val tx = snap.width * 0.06f + i * snap.width * 0.11f
            val tri = Path()
            tri.moveTo(tx, -openH * 0.55f)
            tri.lineTo(tx + 9f * d, -openH * 0.55f + 26f * d)
            tri.lineTo(tx + 18f * d, -openH * 0.55f)
            tri.close()
            canvas.drawPath(tri, CutDraw.fill(teeth))
        }

        // lower jaw with teeth
        val lower = Path()
        lower.moveTo(snap.width * 1.1f, openH * 0.55f)
        lower.lineTo(snap.width * 0.1f, openH * 0.55f)
        lower.lineTo(-snap.width * 0.04f, openH * 0.6f)
        lower.lineTo(-snap.width * 0.1f, openH * 0.92f)
        lower.lineTo(snap.width * 1.1f, snap.height * 0.85f)
        lower.close()
        canvas.drawPath(lower, CutDraw.fill(hideDark))
        for (i in 0 until 6) {
            val tx = snap.width * 0.06f + i * snap.width * 0.11f
            val tri = Path()
            tri.moveTo(tx, openH * 0.55f)
            tri.lineTo(tx + 9f * d, openH * 0.55f - 24f * d)
            tri.lineTo(tx + 18f * d, openH * 0.55f)
            tri.close()
            canvas.drawPath(tri, CutDraw.fill(teeth))
        }

        // angry eye on the snout
        canvas.drawCircle(snap.width * 0.32f, -openH * 0.55f - snap.height * 0.2f, 7f * d, CutDraw.fill(0xFFFFD23F.toInt()))
        canvas.drawCircle(snap.width * 0.32f + 2f * d, -openH * 0.55f - snap.height * 0.2f, 2.6f * d, CutDraw.fill(0xFF1A1A1A.toInt()))
        canvas.restore()

        // impact shock lines when the jaws snap shut
        if (bite > 0.5f && bite < 1f) {
            val a = (1f - CutDraw.seg(bite, 0.5f, 1f))
            for (i in 0 until 8) {
                val ang = Math.toRadians((i * 45f + 22f).toDouble())
                val r1 = snap.width * 0.42f
                val r2 = snap.width * (0.52f + 0.12f * (1f - a))
                val px = snap.cx + kotlin.math.cos(ang).toFloat() * r1
                val py = snap.cy + kotlin.math.sin(ang).toFloat() * r1 * 0.7f
                canvas.drawLine(px, py, px + kotlin.math.cos(ang).toFloat() * (r2 - r1), py + kotlin.math.sin(ang).toFloat() * (r2 - r1) * 0.7f,
                    CutDraw.stroke(0xFFFFE27A.toInt(), 4f * d).also { it.alpha = (220 * a).toInt() })
            }
        }
    }
}

/** 7. A towering tidal wave rolls in from the left, scoops the card up and crashes past the right. */
private class TidalWave(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1350, a, s, act, fin, actionAt = 0.5f) {

    private val deep = 0xFF0B4F8A.toInt()
    private val crest = 0xFF7FD4FF.toInt()
    private val foam = 0xFFF2FBFF.toInt()

    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val W = canvas.width.toFloat()
        val H = canvas.height.toFloat()
        val waveT = CutDraw.easeInOut(CutDraw.seg(t, 0.06f, 0.94f))
        val waveX = CutDraw.lerp(-W * 0.45f, W * 1.35f, waveT)
        val submerge = CutDraw.seg(t, 0.5f, 0.9f)

        // back swell of the wave wall
        val wall = Path()
        wall.moveTo(waveX - W * 0.7f, H)
        wall.lineTo(waveX - W * 0.7f, snap.cy + snap.height * 0.2f)
        wall.quadTo(waveX - snap.width * 0.35f, snap.cy - snap.height * 1.9f, waveX + snap.width * 0.2f, snap.cy - snap.height * 1.25f)
        wall.quadTo(waveX + snap.width * 0.5f, snap.cy - snap.height * 0.6f, waveX + snap.width * 0.44f, snap.cy + snap.height * 0.1f)
        wall.quadTo(waveX + snap.width * 0.32f, H, waveX, H)
        wall.close()
        canvas.drawPath(wall, CutDraw.fill(deep, 220))

        // card: sits still, then gets dragged along with the wave, tilting and going under
        val swept = CutDraw.seg(t, 0.44f, 0.95f)
        val inWave = waveX > snap.cx - snap.width * 0.3f
        val cardCx = snap.cx + CutDraw.easeIn(swept) * (W * 0.9f - snap.cx + snap.width)
        val cardCy = snap.cy + CutDraw.easeIn(swept) * snap.height * 0.5f + kotlin.math.sin(t * 22f) * 6f * d * swept
        if (!inWave || swept < 0.02f) {
            drawCard(canvas, snap.cx, snap.cy)
        } else if (submerge < 0.98f) {
            drawCard(canvas, cardCx, cardCy, rot = swept * 38f, scale = 1f - swept * 0.2f,
                alpha = (255 * (1f - submerge)).toInt().coerceIn(0, 255))
        }

        // front face of the wave + curling crest drawn over the card
        val front = Path()
        front.moveTo(waveX - W * 0.62f, H)
        front.lineTo(waveX - W * 0.62f, snap.cy + snap.height * 0.55f)
        front.quadTo(waveX - snap.width * 0.3f, snap.cy - snap.height * 0.8f, waveX + snap.width * 0.14f, snap.cy - snap.height * 0.55f)
        front.quadTo(waveX + snap.width * 0.36f, snap.cy - snap.height * 0.3f, waveX + snap.width * 0.22f, snap.cy + snap.height * 0.4f)
        front.quadTo(waveX + snap.width * 0.1f, H, waveX - W * 0.1f, H)
        front.close()
        canvas.drawPath(front, CutDraw.fill(0xFF0E6BB0.toInt(), 235))

        // curling foam crest
        val crestPath = Path()
        crestPath.moveTo(waveX - snap.width * 0.28f, snap.cy - snap.height * 0.75f)
        crestPath.quadTo(waveX + snap.width * 0.02f, snap.cy - snap.height * 1.3f, waveX + snap.width * 0.2f, snap.cy - snap.height * 0.95f)
        crestPath.quadTo(waveX + snap.width * 0.28f, snap.cy - snap.height * 0.65f, waveX + snap.width * 0.16f, snap.cy - snap.height * 0.35f)
        canvas.drawPath(crestPath, CutDraw.stroke(crest, 16f * d))
        canvas.drawPath(crestPath, CutDraw.stroke(foam, 7f * d))

        // spray dots flying ahead of the crest
        for (i in 0 until 12) {
            val seed = i * 0.83f
            val sx = waveX + snap.width * (0.15f + 0.4f * ((seed * 3.1f) % 1f))
            val sy = snap.cy - snap.height * (0.6f + 0.8f * ((seed * 7.7f) % 1f)) + kotlin.math.sin(t * 20f + i) * 8f * d
            canvas.drawCircle(sx, sy, (2.5f + (i % 3) * 1.5f) * d, CutDraw.fill(foam, 220))
        }
        // submerged card silhouette under the deep colour
        if (submerge > 0f && submerge < 1f) {
            val under = CutDraw.fill(0xFF08365E.toInt(), (140 * submerge).toInt())
            canvas.drawRoundRect(RectF(cardCx - snap.width * 0.4f, cardCy - snap.height * 0.35f, cardCx + snap.width * 0.4f, cardCy + snap.height * 0.35f), 14f * d, 14f * d, under)
        }
    }
}

/** 8. An industrial mecha crane drops a hydraulic claw from above, clamps the card and hoists it away. */
private class MechaCrane(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1200, a, s, act, fin, actionAt = 0.44f) {

    private val steel = 0xFF5B6573.toInt()
    private val steelDark = 0xFF323A45.toInt()
    private val hazard = 0xFFFFC233.toInt()
    private val spark = 0xFFFFF3A3.toInt()

    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val descend = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.3f))
        val clamp = CutDraw.easeInOut(CutDraw.seg(t, 0.3f, 0.44f))
        val hoist = CutDraw.easeIn(CutDraw.seg(t, 0.46f, 0.9f))
        val fade = CutDraw.seg(t, 0.88f, 1f)

        val cardY = snap.cy - hoist * (snap.cy + snap.height + 260f)
        val cardRot = kotlin.math.sin(t * 26f) * 3f * hoist
        val clawY = CutDraw.lerp(-snap.height * 1.6f, snap.cy - snap.height * 0.62f, descend) - hoist * (snap.cy + snap.height + 200f)
        val clawX = snap.cx

        // vertical crane rail + piston
        canvas.drawRect(clawX - 14f * d, 0f, clawX + 14f * d, clawY - 60f * d, CutDraw.fill(steelDark))
        canvas.drawRect(clawX - 6f * d, 0f, clawX + 6f * d, clawY - 60f * d, CutDraw.fill(steel))
        // hazard stripes on the piston sleeve
        val sleeveTop = clawY - 140f * d
        canvas.drawRect(clawX - 34f * d, sleeveTop, clawX + 34f * d, sleeveTop + 54f * d, CutDraw.fill(steelDark))
        for (i in 0 until 4) {
            canvas.drawRect(clawX - 34f * d + i * 18f * d, sleeveTop + 6f * d, clawX - 34f * d + i * 18f * d + 9f * d, sleeveTop + 48f * d, CutDraw.fill(hazard, 210))
        }

        // the card hanging in the claw
        drawCard(canvas, clawX, cardY, rot = cardRot, alpha = (255 * (1f - fade)).toInt().coerceIn(0, 255))

        // claw head + three fingers closing
        canvas.save()
        canvas.translate(clawX, clawY)
        canvas.drawRoundRect(RectF(-46f * d, -40f * d, 46f * d, 6f * d), 10f * d, 10f * d, CutDraw.fill(steel))
        canvas.drawRect(-46f * d, -10f * d, 46f * d, -2f * d, CutDraw.fill(hazard, 220))
        for (i in -1..1) {
            val startAng = if (i == 0) -8f else (if (i < 0) -38f else 38f)
            val closeAng = if (i == 0) 0f else (if (i < 0) 0f else 0f)
            val ang = CutDraw.lerp(startAng, closeAng, clamp)
            val fingerY = 0f
            canvas.save()
            canvas.translate(i * 34f * d, fingerY)
            canvas.rotate(ang)
            val finger = Path()
            finger.moveTo(-11f * d, 0f)
            finger.lineTo(11f * d, 0f)
            finger.lineTo(7f * d, snap.height * 0.42f)
            finger.lineTo(-7f * d, snap.height * 0.42f)
            finger.close()
            canvas.drawPath(finger, CutDraw.fill(steelDark))
            canvas.drawLine(-9f * d, snap.height * 0.1f, 9f * d, snap.height * 0.1f, CutDraw.stroke(hazard, 3f * d))
            canvas.restore()
        }
        canvas.restore()

        // clamping sparks burst at the moment of contact
        val sp = CutDraw.seg(t, 0.4f, 0.56f)
        if (sp > 0f && sp < 1f) {
            val alpha = (255 * (1f - sp)).toInt()
            for (i in 0 until 12) {
                val ang = Math.toRadians((i * 30.0))
                val r = (20f + sp * 60f) * d
                val sx = snap.cx + kotlin.math.cos(ang).toFloat() * (snap.width * 0.42f + r)
                val sy = snap.cy + kotlin.math.sin(ang).toFloat() * (snap.height * 0.25f + r * 0.6f)
                canvas.drawCircle(sx, sy, (2.2f + (i % 2)) * d, CutDraw.fill(spark, alpha))
                canvas.drawLine(sx, sy, sx + kotlin.math.cos(ang).toFloat() * 14f * d, sy + kotlin.math.sin(ang).toFloat() * 14f * d,
                    CutDraw.stroke(spark, 2.4f * d).also { it.alpha = alpha })
            }
        }
    }
}
