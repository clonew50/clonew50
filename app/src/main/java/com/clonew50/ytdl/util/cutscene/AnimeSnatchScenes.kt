package com.clonew50.ytdl.util.cutscene

import android.app.Activity
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.clonew50.ytdl.util.cutscene.CutSceneFx.Snapshot
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Anime-styled delete cut scenes: shinobi dashes, titan hands, spirit foxes,
 * energy dragons, spiral vortexes and sealing talismans take the card away.
 */
object AnimeSnatchScenes {
    const val count = 12

    fun create(index: Int, activity: Activity, snap: Snapshot, action: () -> Unit, onFinished: () -> Unit): CardSceneEffect =
        when (index) {
            0 -> ShadowDash(activity, snap, action, onFinished)
            1 -> TitanHand(activity, snap, action, onFinished)
            2 -> SpiritFox(activity, snap, action, onFinished)
            3 -> MechaArm(activity, snap, action, onFinished)
            4 -> EnergyDragon(activity, snap, action, onFinished)
            5 -> ShadowHands(activity, snap, action, onFinished)
            6 -> RasenganVortex(activity, snap, action, onFinished)
            7 -> KamuiSpiral(activity, snap, action, onFinished)
            8 -> RaikiriClaw(activity, snap, action, onFinished)
            9 -> ChainYank(activity, snap, action, onFinished)
            10 -> PaperSeal(activity, snap, action, onFinished)
            else -> WindTornado(activity, snap, action, onFinished)
        }
}

private fun rad(deg: Float): Float = (deg * PI / 180.0).toFloat()

/** 1. A shinobi silhouette dashes through with white speed lines, grabs the card and blurs off right. */
private class ShadowDash(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1000, a, s, act, fin, actionAt = 0.34f) {
    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val W = canvas.width.toFloat()
        val H = canvas.height.toFloat()
        val dash = CutDraw.easeIn(CutDraw.seg(t, 0f, 0.34f))
        val carry = CutDraw.easeIn(CutDraw.seg(t, 0.34f, 0.82f))
        val fade = CutDraw.seg(t, 0.78f, 1f)
        val alpha = (255 * (1f - fade)).toInt().coerceIn(0, 255)
        val sx = CutDraw.lerp(-snap.width * 1.4f, snap.cx, dash)
        val sy = snap.cy + sin(t * 11f) * 6f * d
        // white focus flash at grab
        val fl = if (t in 0.26f..0.5f) (1f - CutDraw.seg(t, 0.26f, 0.5f)) else 0f
        if (fl > 0f) AnimeFx.flash(canvas, 0xFFFFFFFF.toInt(), (150 * fl).toInt())
        // horizontal speed streaks
        for (i in 0 until 14) {
            val y = (i * 0.073f + 0.08f) * H
            val len = (90f + (i % 4) * 70f) * d
            val x = W + 200f * d - ((t * 2.6f + i * 0.17f) % 1f) * (W + 400f * d)
            canvas.drawLine(x, y, x + len, y, CutDraw.stroke(0xFFE8F4FF.toInt(), (2f + i % 3) * d).also { it.alpha = (170 * (1f - fade)).toInt() })
        }
        // shinobi silhouette (hooded runner with scarf)
        val bodyX = if (dash < 1f) sx else CutDraw.lerp(snap.cx, W + snap.width, carry)
        canvas.drawCircle(bodyX - 6f * d, sy - snap.height * 0.18f, 14f * d, CutDraw.fill(0xFF0B1020.toInt(), alpha))
        val body = Path()
        body.moveTo(bodyX - 16f * d, sy - snap.height * 0.1f)
        body.lineTo(bodyX + 18f * d, sy - snap.height * 0.05f)
        body.lineTo(bodyX + 26f * d, sy + snap.height * 0.35f)
        body.lineTo(bodyX - 24f * d, sy + snap.height * 0.32f)
        body.close()
        canvas.drawPath(body, CutDraw.fill(0xFF0B1020.toInt(), alpha))
        // fluttering scarf
        val scarf = CutDraw.stroke(0xFFD7263D.toInt(), 6f * d)
        scarf.alpha = alpha
        val sp = Path()
        sp.moveTo(bodyX - 10f * d, sy - snap.height * 0.08f)
        sp.cubicTo(bodyX - 70f * d, sy - 30f * d + sin(t * 22f) * 12f * d, bodyX - 130f * d, sy + 10f * d, bodyX - 190f * d, sy - 18f * d)
        canvas.drawPath(sp, scarf)
        // card in hand
        val cardX = CutDraw.lerp(snap.cx, W + snap.width, carry)
        drawCard(canvas, cardX + 26f * d * dash, sy, rot = 8f * dash + 25f * carry, scale = 1f - 0.15f * carry, alpha = alpha)
        // afterimages behind the runner during carry
        if (carry > 0f && fade < 1f) {
            for (i in 1..4) {
                AnimeFx.glow(canvas, cardX - i * 46f * d, sy, snap.width * 0.42f, 0xFF7DD3FC.toInt(), (70 * (1f - fade) / i).toInt())
            }
        }
    }
}

/** 2. A colossal titan hand descends from the clouds and lifts the card away as steam vents. */
private class TitanHand(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1200, a, s, act, fin, actionAt = 0.52f) {
    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val descend = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.42f))
        val close = CutDraw.seg(t, 0.34f, 0.55f)
        val lift = CutDraw.easeIn(CutDraw.seg(t, 0.55f, 0.92f))
        val fade = CutDraw.seg(t, 0.86f, 1f)
        val handY = CutDraw.lerp(-snap.height * 2.4f, snap.cy - snap.height * 0.2f, descend) - lift * snap.height * 2.2f
        val skin = 0xFFC98A6B.toInt()
        val shade = 0xFF8C5540.toInt()
        // storm clouds at the top
        for (i in 0 until 5) AnimeFx.glowOval(canvas, snap.cx + (i - 2) * snap.width * 0.45f, 30f * d, snap.width * 0.6f, 70f * d, 0xFF3A3F4B.toInt(), (140 * (1f - fade)).toInt())
        // palm and fingers around the card
        canvas.drawRoundRect(RectF(snap.cx - snap.width * 0.75f, handY - snap.height * 0.1f, snap.cx + snap.width * 0.75f, handY + snap.height * 0.95f), 30f * d, 30f * d, CutDraw.fill(skin, (255 * (1f - fade)).toInt()))
        canvas.drawRoundRect(RectF(snap.cx - snap.width * 0.75f, handY + snap.height * 0.62f, snap.cx + snap.width * 0.75f, handY + snap.height * 0.95f), 30f * d, 30f * d, CutDraw.fill(shade, (180 * (1f - fade)).toInt()))
        for (i in -2..2) {
            val fx = snap.cx + i * snap.width * 0.3f
            val ext = CutDraw.lerp(snap.height * 0.7f, snap.height * 0.1f, close)
            val fingerH = snap.height * 0.75f * (if (i == 0) 0.9f else 1f)
            canvas.drawRoundRect(RectF(fx - snap.width * 0.12f, handY - ext - fingerH, fx + snap.width * 0.12f, handY + snap.height * 0.2f), 22f * d, 22f * d, CutDraw.fill(if (i % 2 == 0) skin else shade, (255 * (1f - fade)).toInt()))
            // knuckle crease
            canvas.drawLine(fx - 15f * d, handY - ext - fingerH * 0.55f, fx + 15f * d, handY - ext - fingerH * 0.55f, CutDraw.stroke(shade, 4f * d).also { it.alpha = (180 * (1f - fade)).toInt() })
        }
        // steam jets
        for (i in 0 until 8) {
            val side = if (i % 2 == 0) -1f else 1f
            val sx = snap.cx + side * snap.width * (0.55f + 0.13f * (i / 2))
            val sy = handY + snap.height * 0.35f - ((t * 2.2f + i * 0.2f) % 1f) * 110f * d
            AnimeFx.flame(canvas, sx, sy, 20f * d, 50f * d, 0xFFF1F5F9.toInt(), (120 * fade.coerceAtLeast(0.2f) * (1f - fade).coerceAtLeast(0.05f)).toInt().coerceAtLeast(40), seed = i * 1.7f)
        }
        // card carried up inside the grip
        val cardY = CutDraw.lerp(snap.cy, handY + snap.height * 0.3f, close) - lift * snap.height * 2.2f
        drawCard(canvas, snap.cx, cardY, rot = sin(t * 18f) * 2f, alpha = (255 * (1f - fade)).toInt().coerceIn(0, 255))
        // dust shockwave on contact
        val ring = CutDraw.seg(t, 0.4f, 0.78f)
        if (ring > 0f && ring < 1f) AnimeFx.ring(canvas, snap.cx, snap.cy + snap.height * 0.4f, snap.width * (0.4f + ring * 0.9f), 0xFFFFE8C7.toInt(), 5f * d * (1f - ring), (180 * (1f - ring)).toInt(), 0.35f)
    }
}

/** 3. A spectral nine-tailed fox pounces in, swallows the card in blue foxfire and bounds away. */
private class SpiritFox(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1100, a, s, act, fin, actionAt = 0.46f) {
    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val pounce = CutDraw.easeInOut(CutDraw.seg(t, 0f, 0.44f))
        val leave = CutDraw.easeIn(CutDraw.seg(t, 0.48f, 0.9f))
        val fade = CutDraw.seg(t, 0.84f, 1f)
        val alpha = (255 * (1f - fade)).toInt().coerceIn(0, 255)
        val fire = 0xFF4CC9F0.toInt()
        val deep = 0xFF1B3B6F.toInt()
        val fx = CutDraw.lerp(-snap.width, snap.cx, pounce) + leave * snap.width * 2.2f
        // nine glowing tails fanning behind the fox
        for (i in 0 until 9) {
            val ang = rad(-150f + i * 15f + sin(t * 8f + i) * 6f)
            val len = snap.height * (0.85f + 0.25f * sin(i * 1.3f))
            val tx = fx + cos(ang) * len * 1.4f
            val ty = snap.cy + sin(ang) * len * 0.7f
            AnimeFx.flame(canvas, CutDraw.lerp(fx, tx, 0.55f), CutDraw.lerp(snap.cy, ty, 0.6f), 16f * d, len * 0.55f, fire, (150 * (1f - fade)).toInt(), seed = i * 2.1f)
            canvas.drawLine(fx, snap.cy, tx, ty, CutDraw.stroke(0xFFD8F3FF.toInt(), 4f * d).also { it.alpha = (190 * (1f - fade)).toInt() })
        }
        // fox body silhouette
        val body = Path()
        body.moveTo(fx - snap.width * 0.4f, snap.cy + snap.height * 0.1f)
        body.cubicTo(fx - snap.width * 0.2f, snap.cy - snap.height * 0.3f, fx + snap.width * 0.15f, snap.cy - snap.height * 0.25f, fx + snap.width * 0.38f, snap.cy - snap.height * 0.32f)
        body.lineTo(fx + snap.width * 0.5f, snap.cy - snap.height * 0.48f) // ear
        body.lineTo(fx + snap.width * 0.42f, snap.cy - snap.height * 0.2f)
        body.cubicTo(fx + snap.width * 0.3f, snap.cy + snap.height * 0.25f, fx - snap.width * 0.1f, snap.cy + snap.height * 0.35f, fx - snap.width * 0.4f, snap.cy + snap.height * 0.1f)
        body.close()
        canvas.drawPath(body, CutDraw.fill(deep, alpha))
        canvas.drawPath(body, CutDraw.stroke(fire, 4f * d).also { it.alpha = alpha })
        // glowing eye
        canvas.drawCircle(fx + snap.width * 0.34f, snap.cy - snap.height * 0.3f, 5f * d, CutDraw.fill(0xFFE0FBFF.toInt(), alpha))
        // foxfire burst around the card
        val burst = CutDraw.seg(t, 0.3f, 0.6f)
        if (burst > 0f && fade < 1f) {
            AnimeFx.glow(canvas, snap.cx, snap.cy, snap.width * (0.5f + burst * 0.4f), fire, (140 * (1f - fade) * (1f - CutDraw.seg(t, 0.56f, 0.72f))).toInt())
            AnimeFx.sparks(canvas, snap.cx, snap.cy, 16, snap.width * 0.9f * CutDraw.easeOut(burst), 0xFF9BE7FF.toInt(), (220 * (1f - fade)).toInt(), seed = 4f)
        }
        val cardX = CutDraw.lerp(snap.cx, fx, CutDraw.seg(t, 0.44f, 0.62f)) + leave * snap.width * 2.2f
        val cardA = (255 * (1f - CutDraw.seg(t, 0.46f, 0.62f))).toInt().coerceIn(0, 255)
        if (cardA > 0) drawCard(canvas, cardX, snap.cy, rot = -14f * leave, scale = 1f - 0.25f * leave, alpha = cardA)
    }
}

/** 4. A mecha clamp shoots in on a rocket arm, locks onto the card and retracts with jet flames. */
private class MechaArm(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1050, a, s, act, fin, actionAt = 0.4f) {
    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val W = canvas.width.toFloat()
        val extend = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.38f))
        val clamp = CutDraw.seg(t, 0.3f, 0.44f)
        val retract = CutDraw.easeIn(CutDraw.seg(t, 0.44f, 0.88f))
        val fade = CutDraw.seg(t, 0.82f, 1f)
        val alpha = (255 * (1f - fade)).toInt().coerceIn(0, 255)
        val metal = 0xFF9AA5B1.toInt()
        val dark = 0xFF2B313A.toInt()
        val accent = 0xFFFFB703.toInt()
        val tipX = CutDraw.lerp(W + 160f * d, snap.cx, extend) - retract * (W * 0.7f)
        val tipY = CutDraw.lerp(snap.cy - snap.height * 0.9f, snap.cy, extend) - retract * snap.height * 1.5f
        // segmented arm stretching from off-screen right
        val baseX = W + 80f * d
        val baseY = snap.cy - snap.height * 0.9f
        val segs = 5
        for (i in 0 until segs) {
            val f0 = i / segs.toFloat()
            val f1 = (i + 1) / segs.toFloat()
            val x0 = CutDraw.lerp(baseX, tipX, f0)
            val y0 = CutDraw.lerp(baseY, tipY, f0)
            val x1 = CutDraw.lerp(baseX, tipX, f1)
            val y1 = CutDraw.lerp(baseY, tipY, f1)
            canvas.drawLine(x0, y0, x1, y1, CutDraw.stroke(dark, 30f * d).also { it.alpha = alpha })
            canvas.drawLine(x0, y0, x1, y1, CutDraw.stroke(metal, 18f * d).also { it.alpha = alpha })
            canvas.drawCircle(CutDraw.lerp(x0, x1, 0.5f), CutDraw.lerp(y0, y1, 0.5f), 7f * d, CutDraw.fill(accent, alpha))
        }
        // clamp jaws
        val jaw = CutDraw.lerp(34f * d, 16f * d, clamp)
        for (side in intArrayOf(-1, 1)) {
            canvas.drawRoundRect(RectF(tipX - jaw - 20f * d, tipY + side * jaw * 0.6f - 12f * d, tipX + 10f * d, tipY + side * jaw * 0.6f + 12f * d), 8f * d, 8f * d, CutDraw.fill(dark, alpha))
            canvas.drawRoundRect(RectF(tipX - jaw - 12f * d, tipY + side * (jaw - 4f * d) - 6f * d, tipX + 4f * d, tipY + side * (jaw - 4f * d) + 6f * d), 5f * d, 5f * d, CutDraw.fill(accent, alpha))
        }
        // jet flame from the base
        AnimeFx.flame(canvas, baseX + 30f * d, baseY, 34f * d, (120f + sin(t * 40f) * 20f) * d, 0xFFFF7A1A.toInt(), (200 * alpha / 255f).toInt(), seed = t * 6f)
        AnimeFx.flame(canvas, baseX + 34f * d, baseY, 18f * d, (70f + sin(t * 55f) * 12f) * d, 0xFFFFE27A.toInt(), (230 * alpha / 255f).toInt(), seed = t * 8f)
        // card carried by the clamp
        val cardX = CutDraw.lerp(snap.cx, tipX, retract)
        val cardY = CutDraw.lerp(snap.cy, tipY, retract)
        drawCard(canvas, cardX, cardY, rot = -retract * 26f, scale = 1f - 0.1f * retract, alpha = alpha)
        // lock-on flash
        val lock = 1f - CutDraw.seg(t, 0.36f, 0.52f)
        if (t > 0.34f && lock > 0f) {
            canvas.drawCircle(snap.cx, snap.cy, (snap.width * 0.62f) * (1f - lock * 0.3f), CutDraw.stroke(accent, 3f * d).also { it.alpha = (220 * lock).toInt() })
            canvas.drawLine(snap.cx - 22f * d, snap.cy, snap.cx + 22f * d, snap.cy, CutDraw.stroke(accent, 2f * d).also { it.alpha = (220 * lock).toInt() })
        }
    }
}

/** 5. An eastern energy dragon coils around the card and rockets it up into a storm burst. */
private class EnergyDragon(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1300, a, s, act, fin, actionAt = 0.5f) {
    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val H = canvas.height.toFloat()
        val coil = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.42f))
        val rise = CutDraw.easeIn(CutDraw.seg(t, 0.5f, 0.9f))
        val fade = CutDraw.seg(t, 0.84f, 1f)
        val alpha = (255 * (1f - fade)).toInt().coerceIn(0, 255)
        val teal = 0xFF2EC4B6.toInt()
        val gold = 0xFFFFD166.toInt()
        val segments = 26
        val bodyPath = Path()
        val pts = ArrayList<Pair<Float, Float>>()
        for (i in 0..segments) {
            val f = i / segments.toFloat()
            val ang = f * 5.2f * PI.toFloat() * coil + t * 3f
            val rx = snap.width * (0.72f - coil * 0.18f) * (0.45f + 0.55f * coil)
            val ry = snap.height * 0.42f
            val px = snap.cx + cos(ang) * rx
            val py = CutDraw.lerp(H + 120f * d, snap.cy, coil) + sin(ang) * ry - rise * H * 1.25f
            pts.add(px to py)
            if (i == 0) bodyPath.moveTo(px, py) else bodyPath.lineTo(px, py)
        }
        // glowing under-stroke then thick body
        canvas.drawPath(bodyPath, CutDraw.stroke(teal, 34f * d).also { it.alpha = (90 * (1f - fade)).toInt() })
        canvas.drawPath(bodyPath, CutDraw.stroke(teal, 22f * d).also { it.alpha = alpha })
        canvas.drawPath(bodyPath, CutDraw.stroke(0xFFB8FFF4.toInt(), 7f * d).also { it.alpha = alpha })
        // dorsal gold spines
        for (i in 2 until segments step 3) {
            val (px, py) = pts[i]
            val p = Path()
            p.moveTo(px - 8f * d, py - 10f * d)
            p.lineTo(px, py - 30f * d)
            p.lineTo(px + 8f * d, py - 10f * d)
            p.close()
            canvas.drawPath(p, CutDraw.fill(gold, alpha))
        }
        // dragon head at the tip
        val (hx, hy) = pts.last()
        canvas.drawCircle(hx, hy, 20f * d, CutDraw.fill(teal, alpha))
        canvas.drawCircle(hx, hy, 11f * d, CutDraw.fill(0xFFE8FFF9.toInt(), alpha))
        canvas.drawCircle(hx + 6f * d, hy - 3f * d, 4f * d, CutDraw.fill(0xFFFF3B5C.toInt(), alpha))
        AnimeFx.flame(canvas, hx - 26f * d, hy + 6f * d, 12f * d, 40f * d, gold, alpha, seed = t * 9f)
        // storm cloud burst at the top
        val burst = CutDraw.seg(t, 0.56f, 0.9f)
        if (burst > 0f && burst < 1f) {
            AnimeFx.glowOval(canvas, snap.cx, 40f * d, snap.width * (0.6f + burst * 0.5f), 90f * d, gold, (160 * (1f - burst)).toInt())
            AnimeFx.ring(canvas, snap.cx, 50f * d, snap.width * (0.3f + burst * 0.8f), teal, 5f * d * (1f - burst), (200 * (1f - burst)).toInt(), 0.6f)
            for (i in 0 until 4) CutDraw.lightning(canvas, snap.cx + (i - 1.5f) * 40f * d, 60f * d, snap.cx + (i - 1.5f) * 80f * d, 190f * d, i + t * 10f, 3f * d, gold, (230 * (1f - burst)).toInt())
        }
        // card lifted by the coil
        drawCard(canvas, snap.cx, CutDraw.lerp(snap.cy, -snap.height, rise), rot = sin(t * 14f) * 6f, scale = 1f - 0.25f * rise, alpha = alpha)
    }
}

/** 6. Shadow hands crawl up from a pool of ink, wrap the card and drag it under. */
private class ShadowHands(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1150, a, s, act, fin, actionAt = 0.56f) {
    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val ink = 0xFF140A24.toInt()
        val purple = 0xFF8B5CF6.toInt()
        val grow = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.34f))
        val wrap = CutDraw.seg(t, 0.34f, 0.56f)
        val pull = CutDraw.easeIn(CutDraw.seg(t, 0.56f, 0.92f))
        val fade = CutDraw.seg(t, 0.86f, 1f)
        // ink pool spreading under the card
        val poolW = snap.width * (0.4f + grow * 0.55f)
        val poolY = snap.cy + snap.height * 0.42f
        canvas.drawOval(RectF(snap.cx - poolW, poolY - 26f * d, snap.cx + poolW, poolY + 34f * d), CutDraw.fill(ink, (235 * (1f - fade)).toInt()))
        AnimeFx.ring(canvas, snap.cx, poolY, poolW * (0.7f + 0.25f * sin(t * 10f)), purple, 3f * d, (170 * grow * (1f - fade)).toInt(), 0.16f)
        // shadow fingers rising
        for (i in 0 until 7) {
            val f = i / 6f
            val bx = snap.cx - snap.width * 0.48f + f * snap.width * 0.96f
            val reach = grow * snap.height * (0.55f + 0.15f * sin(i * 1.7f))
            val curl = wrap * 16f * d * (if (i % 2 == 0) 1f else -1f)
            val tipX = bx + curl + pull * (snap.cx - bx) * 0.5f
            val tipY = CutDraw.lerp(poolY, snap.cy + snap.height * 0.2f, grow) - reach * 0.3f + pull * snap.height * 0.6f
            val path = Path()
            path.moveTo(bx - 14f * d, poolY + 10f * d)
            path.quadTo(bx - 18f * d + curl, (poolY + tipY) / 2f, tipX, tipY)
            path.quadTo(bx + 18f * d + curl, (poolY + tipY) / 2f, bx + 14f * d, poolY + 10f * d)
            path.close()
            canvas.drawPath(path, CutDraw.fill(ink, (245 * (1f - fade)).toInt()))
            canvas.drawPath(path, CutDraw.stroke(purple, 2.5f * d).also { it.alpha = (170 * (1f - fade)).toInt() })
            // claw tips
            for (c in -1..1) {
                canvas.drawLine(tipX, tipY, tipX + c * 7f * d, tipY - 14f * d, CutDraw.stroke(ink, 6f * d).also { it.alpha = (245 * (1f - fade)).toInt() })
            }
        }
        // purple embers rising
        AnimeFx.embers(canvas, snap.cx, snap.cy, 18, snap.width * 0.8f, CutDraw.seg(t, 0.2f, 1f), purple, (220 * (1f - fade)).toInt(), seed = 2.4f)
        // card dragged into the pool
        val cardY = snap.cy + pull * snap.height * 0.75f
        val cardScale = 1f - pull * 0.35f
        drawCard(canvas, snap.cx, cardY, rot = pull * 10f + sin(t * 16f) * 2f, scale = cardScale, alpha = (255 * (1f - fade)).toInt().coerceIn(0, 255))
        // ripple ring at the sink point
        if (pull > 0.2f) {
            val rp = CutDraw.seg(t, 0.6f, 0.94f)
            AnimeFx.ring(canvas, snap.cx, poolY, poolW * (0.35f + rp * 0.85f), purple, 4f * d * (1f - rp), (220 * (1f - rp)).toInt(), 0.18f)
        }
    }
}

/** 7. A crackling blue sphere spins up beside the card, inhales it and bursts in a blinding flash. */
private class RasenganVortex(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1100, a, s, act, fin, actionAt = 0.62f) {
    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val blue = 0xFF3A86FF.toInt()
        val cyan = 0xFF7DD3FC.toInt()
        val form = CutDraw.easeOutBack(CutDraw.seg(t, 0f, 0.34f)).coerceAtLeast(0f)
        val suck = CutDraw.easeIn(CutDraw.seg(t, 0.3f, 0.62f))
        val pop = CutDraw.seg(t, 0.62f, 0.92f)
        val fade = CutDraw.seg(t, 0.88f, 1f)
        val orbX = CutDraw.lerp(snap.cx + snap.width * 0.65f, snap.cx, suck)
        val orbY = snap.cy
        val orbR = (snap.height * 0.42f) * form * (1f - pop * 0.4f) + 6f * d
        // swirling sphere
        AnimeFx.glow(canvas, orbX, orbY, orbR * 2.2f, blue, (170 * (1f - pop)).toInt())
        canvas.drawCircle(orbX, orbY, orbR, CutDraw.fill(blue, (230 * (1f - pop)).toInt().coerceIn(0, 255)))
        canvas.drawCircle(orbX, orbY, orbR * 0.72f, CutDraw.fill(cyan, (220 * (1f - pop)).toInt().coerceIn(0, 255)))
        canvas.drawCircle(orbX, orbY, orbR * 0.34f, CutDraw.fill(0xFFFFFFFF.toInt(), (240 * (1f - pop)).toInt().coerceIn(0, 255)))
        AnimeFx.spiral(canvas, orbX, orbY, orbR * 1.7f, 0xFFE0F2FF.toInt(), (230 * (1f - pop)).toInt(), rot = t * 900f, arms = 4)
        // arcs jumping off the sphere
        for (i in 0 until 6) {
            val ang = rad(i * 60f + t * 300f)
            val ex = orbX + cos(ang) * orbR * 2.1f
            val ey = orbY + sin(ang) * orbR * 2.1f
            CutDraw.lightning(canvas, orbX, orbY, ex, ey, i + t * 30f, 2.5f * d, cyan, (220 * (1f - pop)).toInt())
        }
        // inward wind streaks
        if (suck > 0f && pop < 1f) {
            for (i in 0 until 12) {
                val ang = rad(i * 30f + t * 140f)
                val d0 = snap.width * (1.2f - suck * 0.85f)
                val x0 = orbX + cos(ang) * d0
                val y0 = orbY + sin(ang) * d0 * 0.6f
                canvas.drawLine(x0, y0, orbX + cos(ang) * d0 * 0.72f, orbY + sin(ang) * d0 * 0.43f, CutDraw.stroke(cyan, 2.5f * d).also { it.alpha = (200 * (1f - pop)).toInt() })
            }
        }
        // card spiralling into the orb
        val cardF = CutDraw.seg(t, 0.26f, 0.6f)
        val cardA = (255 * (1f - cardF)).toInt().coerceIn(0, 255)
        if (cardA > 0) {
            val ang = cardF * 3f * PI.toFloat()
            val rr = (1f - cardF) * snap.width * 0.6f
            drawCard(canvas, orbX + cos(ang) * rr, orbY + sin(ang) * rr * 0.6f, rot = cardF * 360f, scale = 1f - cardF * 0.75f, alpha = cardA)
        }
        // release flash and ring
        if (pop > 0f && pop < 1f) {
            AnimeFx.flash(canvas, 0xFFFFFFFF.toInt(), (180 * (1f - pop) * (1f - pop)).toInt())
            AnimeFx.ring(canvas, orbX, orbY, orbR * (1.6f + pop * 3.4f), cyan, 6f * d * (1f - pop), (240 * (1f - pop)).toInt())
            AnimeFx.sparks(canvas, orbX, orbY, 20, orbR * (2.2f + pop * 3f), cyan, (220 * (1f - pop)).toInt(), seed = 8f)
            AnimeFx.speedLines(canvas, orbX, orbY, orbR * 1.4f + pop * 240f * d, orbR * 3.4f + pop * 420f * d, 26, 0xFFE0F2FF.toInt(), (180 * (1f - pop)).toInt(), phase = t)
        }
        if (fade < 1f) { /* fade window keeps ring timing */ }
    }
}

/** 8. Space warps into a spiral vortex behind the card and twists it out of existence. */
private class KamuiSpiral(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1000, a, s, act, fin, actionAt = 0.5f) {
    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val open = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.3f))
        val twist = CutDraw.easeIn(CutDraw.seg(t, 0.28f, 0.8f))
        val close = CutDraw.seg(t, 0.74f, 1f)
        val violet = 0xFF7B2CBF.toInt()
        val cold = 0xFFE0AAFF.toInt()
        val r = snap.width * (0.35f + open * 0.85f) * (1f - close * 0.85f)
        // dark warped core
        canvas.drawCircle(snap.cx, snap.cy, r, CutDraw.fill(0xFF05010F.toInt(), (230 * (1f - close)).toInt().coerceIn(0, 255)))
        AnimeFx.glow(canvas, snap.cx, snap.cy, r * 1.6f, violet, (150 * open * (1f - close)).toInt())
        // concentric twisting rings
        for (i in 0 until 5) {
            val f = (i + 1) / 5f
            AnimeFx.spiral(canvas, snap.cx, snap.cy, r * (0.45f + f * 0.75f), if (i % 2 == 0) cold else violet, (220 * open * (1f - close)).toInt(), rot = t * 1020f * f, arms = 2)
        }
        AnimeFx.ring(canvas, snap.cx, snap.cy, r * 1.12f, cold, 4f * d * (1f - close), (230 * open * (1f - close)).toInt())
        // card twisting into the centre with rotation and scale
        val ang = twist * 2.6f * PI.toFloat()
        val rr = (1f - twist) * snap.width * 0.42f
        val cardA = (255 * (1f - CutDraw.seg(t, 0.56f, 0.82f))).toInt().coerceIn(0, 255)
        if (cardA > 0) {
            drawCard(canvas, snap.cx + cos(ang) * rr, snap.cy + sin(ang) * rr, rot = twist * 520f, scale = 1f - twist * 0.92f, alpha = cardA)
        }
        // collapse flash
        if (close > 0f && close < 1f) {
            AnimeFx.glow(canvas, snap.cx, snap.cy, r * 1.2f + 80f * d * close, cold, (220 * (1f - close)).toInt())
            AnimeFx.sparks(canvas, snap.cx, snap.cy, 12, 160f * d * close, cold, (200 * (1f - close)).toInt(), seed = 3f)
        }
    }
}

/** 9. A lightning-charged claw streaks across diagonally, snatches the card and bolts to the top-right. */
private class RaikiriClaw(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(950, a, s, act, fin, actionAt = 0.36f) {
    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val W = canvas.width.toFloat()
        val cyan = 0xFF9BF6FF.toInt()
        val blue = 0xFF2563EB.toInt()
        val dash = CutDraw.easeIn(CutDraw.seg(t, 0f, 0.36f))
        val leave = CutDraw.easeIn(CutDraw.seg(t, 0.36f, 0.8f))
        val fade = CutDraw.seg(t, 0.78f, 1f)
        val alpha = (255 * (1f - fade)).toInt().coerceIn(0, 255)
        val startX = -snap.width
        val startY = snap.cy + snap.height * 0.9f
        val endX = W + snap.width
        val endY = snap.cy - snap.height * 1.1f
        val cx = if (dash < 1f) CutDraw.lerp(startX, snap.cx, dash) else CutDraw.lerp(snap.cx, endX, leave)
        val cy = if (dash < 1f) CutDraw.lerp(startY, snap.cy, dash) else CutDraw.lerp(snap.cy, endY, leave)
        // lightning trail behind the claw
        val trail = if (dash < 1f) dash else 1f - leave * 0.4f
        if (trail > 0.02f) {
            AnimeFx.beam(canvas, CutDraw.lerp(cx, startX, 0.75f * trail), CutDraw.lerp(cy, startY, 0.75f * trail), cx, cy, 10f * d, 0xFFFFFFFF.toInt(), cyan, (200 * (1f - fade)).toInt())
            for (i in 0 until 4) {
                CutDraw.lightning(canvas, cx, cy, cx - 140f * d + i * 60f * d, cy + (i - 1.5f) * 50f * d, i * 3f + t * 40f, 3f * d, cyan, (230 * (1f - fade)).toInt())
            }
        }
        // bright claw mark flash at the grab moment
        val hit = 1f - CutDraw.seg(t, 0.32f, 0.56f)
        if (t > 0.3f && hit > 0f) {
            AnimeFx.flash(canvas, 0xFFE0F7FF.toInt(), (170 * hit * hit).toInt())
            for (i in -1..1) {
                val off = i * 13f * d
                canvas.drawLine(snap.cx - snap.width * 0.7f, snap.cy + snap.height * 0.6f + off, snap.cx + snap.width * 0.7f, snap.cy - snap.height * 0.7f + off, CutDraw.stroke(0xFFFFFFFF.toInt(), 4f * d).also { it.alpha = (240 * hit).toInt() })
            }
            AnimeFx.sparks(canvas, snap.cx, snap.cy, 18, snap.width * 0.9f, cyan, (240 * hit).toInt(), seed = 5f)
        }
        // claw silhouette (three hooked talons)
        for (i in -1..1) {
            val p = Path()
            p.moveTo(cx + i * 12f * d, cy - 20f * d)
            p.quadTo(cx + i * 20f * d + 26f * d, cy + 4f * d, cx + i * 14f * d + 10f * d, cy + 34f * d)
            p.quadTo(cx + i * 12f * d + 4f * d, cy + 6f * d, cx + i * 12f * d, cy - 20f * d)
            p.close()
            canvas.drawPath(p, CutDraw.fill(0xFF101827.toInt(), alpha))
            canvas.drawPath(p, CutDraw.stroke(cyan, 2.5f * d).also { it.alpha = alpha })
        }
        // card in the claw
        val cardX = if (dash < 1f) CutDraw.lerp(snap.cx, snap.cx, 0f) else CutDraw.lerp(snap.cx, endX, leave)
        val cardY = if (dash < 1f) snap.cy else CutDraw.lerp(snap.cy, endY, leave)
        val grab = CutDraw.seg(t, 0.3f, 0.42f)
        drawCard(canvas, cardX, cardY, rot = leave * 34f, scale = 1f - 0.18f * leave, alpha = alpha * grab.coerceAtLeast(0.2f).toInt())
        if (fade < 1f) {
            AnimeFx.glow(canvas, cx, cy, 80f * d, blue, (120 * (1f - fade)).toInt())
        }
    }
}

/** 10. A glowing chain fires from the upper corner, wraps the card and yanks it away with sparks. */
private class ChainYank(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1050, a, s, act, fin, actionAt = 0.46f) {
    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val fire = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.34f))
        val wrap = CutDraw.seg(t, 0.3f, 0.48f)
        val yank = CutDraw.easeIn(CutDraw.seg(t, 0.48f, 0.86f))
        val fade = CutDraw.seg(t, 0.82f, 1f)
        val alpha = (255 * (1f - fade)).toInt().coerceIn(0, 255)
        val gold = 0xFFFFC857.toInt()
        val steel = 0xFF9CA3AF.toInt()
        val ax = -60f * d
        val ay = snap.cy - snap.height * 2.1f
        // card pulled toward the anchor
        val cardX = CutDraw.lerp(snap.cx, ax, yank)
        val cardY = CutDraw.lerp(snap.cy, ay, yank)
        // chain links from anchor to the card
        val tipX = CutDraw.lerp(ax, cardX, fire)
        val tipY = CutDraw.lerp(ay, cardY, fire)
        val links = 16
        for (i in 0..links) {
            val f = i / links.toFloat()
            val lx = CutDraw.lerp(ax, tipX, f)
            val ly = CutDraw.lerp(ay, tipY, f)
            val ang = rad(i * 18f)
            val linkW = 12f * d
            val linkH = 7f * d
            canvas.save()
            canvas.translate(lx, ly)
            canvas.rotate(Math.toDegrees(kotlin.math.atan2((tipY - ay).toDouble(), (tipX - ax).toDouble())).toFloat() + 90f)
            val p = CutDraw.stroke(if (i % 2 == 0) gold else steel, 4.5f * d)
            p.alpha = alpha
            canvas.drawOval(RectF(-linkW, -linkH, linkW, linkH), p)
            canvas.restore()
        }
        // hook head
        canvas.drawCircle(tipX, tipY, 12f * d, CutDraw.fill(gold, alpha))
        canvas.drawCircle(tipX, tipY, 5f * d, CutDraw.fill(0xFF3B2F13.toInt(), alpha))
        // wrap glow around the card
        if (wrap > 0f && fade < 1f) {
            AnimeFx.glow(canvas, cardX, cardY, snap.width * 0.75f, gold, (140 * wrap * (1f - fade)).toInt())
            for (i in 0..3) {
                val ang = rad(i * 45f + 20f)
                val dx = cos(ang) * snap.width * 0.55f * wrap
                val dy = sin(ang) * snap.height * 0.42f * wrap
                canvas.drawLine(cardX - dx, cardY - dy, cardX + dx, cardY + dy, CutDraw.stroke(gold, 4f * d).also { it.alpha = (220 * (1f - fade)).toInt() })
            }
            AnimeFx.sparks(canvas, cardX, cardY, 14, snap.width * 0.8f, 0xFFFFE8A3.toInt(), (230 * (1f - fade)).toInt(), seed = 6f)
        }
        drawCard(canvas, cardX, cardY, rot = -yank * 42f + sin(t * 20f) * 3f, scale = 1f - 0.2f * yank, alpha = alpha)
    }
}

/** 11. Talisman papers slap onto the card, a seal ring burns and the card vanishes in a puff. */
private class PaperSeal(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1100, a, s, act, fin, actionAt = 0.68f) {
    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val gather = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.38f))
        val stick = CutDraw.seg(t, 0.34f, 0.5f)
        val burn = CutDraw.seg(t, 0.52f, 0.78f)
        val fade = CutDraw.seg(t, 0.8f, 1f)
        val paper = 0xFFF8F1D8.toInt()
        val ink = 0xFF7C2D12.toInt()
        val red = 0xFFE63946.toInt()
        // talismans flying in around the card
        for (i in 0 until 6) {
            val ang = rad(i * 60f + 15f + t * 60f)
            val orbit = snap.width * (0.9f - gather * 0.42f)
            val px = snap.cx + cos(ang) * orbit
            val py = snap.cy + sin(ang) * orbit * 0.55f
            val size = 22f * d
            canvas.save()
            canvas.translate(px, py)
            canvas.rotate(i * 37f + t * 180f)
            canvas.drawRect(-size * 0.42f, -size, size * 0.42f, size, CutDraw.fill(paper, (255 - burn * 90).toInt().coerceIn(0, 255)))
            canvas.drawRect(-size * 0.42f, -size, size * 0.42f, size, CutDraw.stroke(red, 1.8f * d).also { it.alpha = 230 })
            canvas.drawLine(0f, -size * 0.75f, 0f, size * 0.75f, CutDraw.stroke(ink, 2.4f * d).also { it.alpha = 200 })
            canvas.drawLine(-size * 0.22f, -size * 0.35f, size * 0.22f, -size * 0.35f, CutDraw.stroke(ink, 2f * d).also { it.alpha = 200 })
            canvas.drawLine(-size * 0.22f, size * 0.25f, size * 0.22f, size * 0.25f, CutDraw.stroke(ink, 2f * d).also { it.alpha = 200 })
            canvas.restore()
        }
        // burning seal ring on the card
        if (stick > 0f) {
            AnimeFx.magicCircle(canvas, snap.cx, snap.cy, snap.width * 0.62f * stick, red, (220 * (1f - fade)).toInt(), rot = t * 220f, squashY = 0.62f)
            AnimeFx.ring(canvas, snap.cx, snap.cy, snap.width * 0.68f * stick, 0xFFFCA311.toInt(), 4f * d, (230 * burn * (1f - fade)).toInt(), 0.62f)
        }
        // card compressing into a bright dot
        val shrink = 1f - CutDraw.easeIn(CutDraw.seg(t, 0.56f, 0.78f)) * 0.96f
        val cardAlpha = (255 * (1f - fade) * (1f - CutDraw.seg(t, 0.72f, 0.82f))).toInt().coerceIn(0, 255)
        drawCard(canvas, snap.cx, snap.cy, rot = sin(t * 30f) * 3f, scale = shrink, alpha = cardAlpha)
        // burst when the seal fires
        val pop = CutDraw.seg(t, 0.72f, 0.94f)
        if (pop > 0f && pop < 1f) {
            AnimeFx.glow(canvas, snap.cx, snap.cy, snap.width * (0.6f + pop * 0.7f), 0xFFFFD166.toInt(), (230 * (1f - pop)).toInt())
            AnimeFx.flash(canvas, 0xFFFFF3C4.toInt(), (140 * (1f - pop) * (1f - pop)).toInt())
            AnimeFx.sparks(canvas, snap.cx, snap.cy, 22, snap.width * (0.7f + pop * 0.8f), red, (230 * (1f - pop)).toInt(), seed = 9f)
            AnimeFx.embers(canvas, snap.cx, snap.cy, 14, snap.width * 0.9f, pop, paper, (210 * (1f - pop)).toInt(), seed = 1f)
        }
    }
}

/** 12. A green wind tornado spins up under the card and carries it up the funnel. */
private class WindTornado(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1150, a, s, act, fin, actionAt = 0.52f) {
    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val H = canvas.height.toFloat()
        val green = 0xFF6EE7B7.toInt()
        val mint = 0xFFD1FAE5.toInt()
        val spin = CutDraw.seg(t, 0f, 0.28f)
        val lift = CutDraw.easeIn(CutDraw.seg(t, 0.3f, 0.86f))
        val fade = CutDraw.seg(t, 0.8f, 1f)
        val alpha = (255 * (1f - fade)).toInt().coerceIn(0, 255)
        val baseY = snap.cy + snap.height * 0.5f
        // funnel silhouette + helical wind strokes
        for (i in 0 until 18) {
            val f = i / 17f
            val y = CutDraw.lerp(baseY + 40f * d, -60f * d, f) - lift * 120f * d
            val half = (snap.width * (0.28f + f * 0.85f)) * spin
            val wob = sin(t * 16f + i * 0.8f) * 12f * d
            val p = CutDraw.stroke(if (i % 2 == 0) green else mint, (3f + f * 3f) * d, Paint.Cap.ROUND)
            p.alpha = (150 * (1f - fade)).toInt()
            canvas.drawArc(RectF(snap.cx - half + wob, y - 16f * d, snap.cx + half + wob, y + 16f * d), 190f, 160f, false, p)
            if (i % 4 == 0) AnimeFx.flame(canvas, snap.cx + half * 0.6f, y, 10f * d, 32f * d, green, (130 * (1f - fade)).toInt(), seed = i + t * 8f)
        }
        // wide swirl fading at the top
        AnimeFx.glowOval(canvas, snap.cx, baseY, snap.width * 0.6f, 40f * d, green, (120 * spin * (1f - fade)).toInt())
        // card spiralling upward
        val ang = lift * 4.2f * PI.toFloat()
        val rx = snap.width * 0.26f * lift
        val cardX = snap.cx + cos(ang) * rx
        val cardY = snap.cy - lift * (H * 0.78f)
        drawCard(canvas, cardX, cardY, rot = lift * 480f, scale = 1f - lift * 0.45f, alpha = alpha)
        // wind slash crescents
        for (i in 0 until 4) {
            val f = (t * 2.4f + i * 0.25f) % 1f
            val r = snap.width * (0.35f + f * 0.7f)
            AnimeFx.slashArc(canvas, snap.cx + (i - 1.5f) * 20f * d, baseY - f * snap.height * 0.7f, r, -160f + i * 70f, 70f, 4f * d, mint, ((210 * (1f - f) * (1f - fade)).toInt()).coerceIn(0, 255))
        }
        // debris leaves
        AnimeFx.embers(canvas, snap.cx, baseY, 16, snap.width * 0.7f, CutDraw.seg(t, 0.1f, 1f), green, (210 * (1f - fade)).toInt(), seed = 7f)
    }
}
