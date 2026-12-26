package com.clonew50.ytdl.util.cutscene

import android.app.Activity
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.clonew50.ytdl.util.cutscene.CutSceneFx.Snapshot

/**
 * Slice scenes used when a download is cancelled: a weapon or energy beam
 * cuts the captured card apart and the pieces fall or fly away.
 */
object SliceScenes {
    const val count = 8

    fun create(index: Int, activity: Activity, snap: Snapshot, action: () -> Unit, onFinished: () -> Unit): CardSceneEffect =
        when (index) {
            0 -> KatanaSlash(activity, snap, action, onFinished)
            1 -> DualBladesX(activity, snap, action, onFinished)
            2 -> LaserHorizon(activity, snap, action, onFinished)
            3 -> LightsaberCleave(activity, snap, action, onFinished)
            4 -> ChainsawRip(activity, snap, action, onFinished)
            5 -> GiantScissors(activity, snap, action, onFinished)
            6 -> ShurikenShred(activity, snap, action, onFinished)
            else -> BattleAxeDrop(activity, snap, action, onFinished)
        }

    internal fun cutHalf(w: Float, h: Float, x1: Float, y1: Float, x2: Float, y2: Float, keepLeft: Boolean): Path =
        CutDraw.halfPlane(w, h, x1, y1, x2, y2, keepLeft)
}

/** 0. Samurai katana: one razor slash corner-to-corner, the two halves slide apart and drop. */
private class KatanaSlash(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1050, a, s, act, fin, actionAt = 0.3f) {

    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val slash = CutDraw.easeOut(CutDraw.seg(t, 0.08f, 0.3f))
        val fall = CutDraw.easeIn(CutDraw.seg(t, 0.3f, 0.92f))
        val fade = CutDraw.seg(t, 0.75f, 1f)
        val w = snap.width
        val h = snap.height
        val alpha = (255 * (1f - fade)).toInt().coerceIn(0, 255)
        val half = CutDraw.halfPlane(w, h, -w, -h, w, h, true)
        val half2 = CutDraw.halfPlane(w, h, -w, -h, w, h, false)
        val nx = 0.7071f
        val ny = -0.7071f
        val sep = fall * Math.max(w, h) * 0.45f
        val drop = fall * fall * h * 1.6f

        // the two halves separate perpendicular to the cut and fall
        drawCardPiece(canvas, half, snap.cx - nx * sep, snap.cy - ny * sep + drop, rot = -fall * 26f, alpha = alpha)
        drawCardPiece(canvas, half2, snap.cx + nx * sep, snap.cy + ny * sep + drop * 1.15f, rot = fall * 34f, alpha = alpha)

        // katana blade sweeps along the cut line
        val len = Math.hypot(w.toDouble(), h.toDouble()).toFloat() * 1.5f
        val sweep = CutDraw.seg(t, 0f, 0.32f)
        if (sweep < 1f) {
            val bx = CutDraw.lerp(snap.cx - len, snap.cx + len, slash)
            val by = CutDraw.lerp(snap.cy - len, snap.cy + len, slash)
            val alphaBlade = if (t > 0.28f) (255 * (1f - CutDraw.seg(t, 0.28f, 0.5f))).toInt() else 255
            val blade = CutDraw.stroke(0xFFE8F4FF.toInt(), 7f * d)
            blade.alpha = alphaBlade.coerceIn(0, 255)
            canvas.drawLine(snap.cx - len, snap.cy - len, bx, by, blade)
            // bright edge trail
            val trail = CutDraw.stroke(0xFF7AD7FF.toInt(), 3f * d)
            trail.alpha = (alphaBlade * 0.8f).toInt().coerceIn(0, 255)
            canvas.drawLine(snap.cx - len * 0.5f, snap.cy - len * 0.5f, bx, by, trail)
            // hilt
            canvas.drawLine(bx, by, bx - 34f * d * 0.7f, by + 34f * d * 0.7f, CutDraw.stroke(0xFF1F2430.toInt(), 10f * d))
            canvas.drawLine(bx - 6f * d, by + 6f * d, bx - 22f * d, by + 22f * d, CutDraw.stroke(0xFFFFC233.toInt(), 8f * d))
        }
        // the white-hot cut line lingers briefly
        val glow = 1f - CutDraw.seg(t, 0.3f, 0.7f)
        if (glow > 0f) {
            val p = CutDraw.stroke(0xFFFFFFFF.toInt(), 5f * d)
            p.alpha = (230 * glow).toInt().coerceIn(0, 255)
            canvas.drawLine(snap.cx - w * 0.55f, snap.cy - h * 0.55f, snap.cx + w * 0.55f, snap.cy + h * 0.55f, p)
        }
    }
}

/** 1. Twin swords cross in an X, splitting the card into four shards that spin outward. */
private class DualBladesX(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1100, a, s, act, fin, actionAt = 0.34f) {

    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val cut1 = CutDraw.easeOut(CutDraw.seg(t, 0.06f, 0.24f))
        val cut2 = CutDraw.easeOut(CutDraw.seg(t, 0.2f, 0.38f))
        val fly = CutDraw.easeOut(CutDraw.seg(t, 0.38f, 0.95f))
        val fade = CutDraw.seg(t, 0.72f, 1f)
        val w = snap.width
        val h = snap.height
        val alpha = (255 * (1f - fade)).toInt().coerceIn(0, 255)

        if (t < 0.2f) {
            drawCard(canvas, snap.cx, snap.cy)
        } else {
            val d1 = CutDraw.halfPlane(w, h, -w, -h, w, h, true)
            val d2 = CutDraw.halfPlane(w, h, -w, -h, w, h, false)
            val e1 = CutDraw.halfPlane(w, h, -w, h, w, -h, true)
            val e2 = CutDraw.halfPlane(w, h, -w, h, w, -h, false)
            fun piece(p: Path, q: Path): Path = Path().apply { op(p, q, Path.Op.INTERSECT) }
            val pieces = arrayOf(
                piece(d1, e1) to floatArrayOf(-1f, -1f),
                piece(d1, e2) to floatArrayOf(1f, -1f),
                piece(d2, e1) to floatArrayOf(-1f, 1f),
                piece(d2, e2) to floatArrayOf(1f, 1f)
            )
            for ((i, pair) in pieces.withIndex()) {
                val p = pair.first
                val dir = pair.second
                val dist = fly * Math.max(w, h) * 0.55f
                drawCardPiece(
                    canvas, p,
                    snap.cx + dir[0] * dist,
                    snap.cy + dir[1] * dist + fly * fly * h * 0.7f,
                    rot = dir[0] * dir[1] * fly * 180f + fly * 20f * dir[0],
                    alpha = alpha
                )
            }
        }

        // blade 1 sweeps top-left -> bottom-right
        val len = Math.hypot(w.toDouble(), h.toDouble()).toFloat() * 1.4f
        if (cut1 < 1f) {
            val bx = CutDraw.lerp(snap.cx - len, snap.cx + len, cut1)
            val by = CutDraw.lerp(snap.cy - len, snap.cy + len, cut1)
            canvas.drawLine(snap.cx - len, snap.cy - len, bx, by, CutDraw.stroke(0xFFD8ECFF.toInt(), 6f * d))
            canvas.drawLine(bx, by, bx - 26f * d, by - 26f * d, CutDraw.stroke(0xFFFFD166.toInt(), 7f * d))
        }
        // blade 2 sweeps bottom-left -> top-right
        if (t >= 0.18f && cut2 < 1f) {
            val bx = CutDraw.lerp(snap.cx - len, snap.cx + len, cut2)
            val by = CutDraw.lerp(snap.cy + len, snap.cy - len, cut2)
            canvas.drawLine(snap.cx - len, snap.cy + len, bx, by, CutDraw.stroke(0xFFFFD8E0.toInt(), 6f * d))
            canvas.drawLine(bx, by, bx - 26f * d, by + 26f * d, CutDraw.stroke(0xFFFF6B8B.toInt(), 7f * d))
        }
        // crossing flash
        val flash = if (t >= 0.36f) 1f - CutDraw.seg(t, 0.36f, 0.55f) else 0f
        if (flash > 0f) {
            val cx = snap.cx
            val cy = snap.cy
            CutDraw.sparkle(canvas, cx, cy, w * 0.42f * flash, 0xFFFFFFFF.toInt(), (255 * flash).toInt())
            CutDraw.sparkle(canvas, cx, cy, w * 0.2f * flash, 0xFFB8E6FF.toInt(), 255)
            for (i in 0 until 8) {
                val ang = Math.toRadians(i * 45.0)
                val r1 = w * 0.15f
                val r2 = w * (0.3f + 0.25f * (1f - flash))
                canvas.drawLine(
                    cx + kotlin.math.cos(ang).toFloat() * r1, cy + kotlin.math.sin(ang).toFloat() * r1,
                    cx + kotlin.math.cos(ang).toFloat() * r2, cy + kotlin.math.sin(ang).toFloat() * r2,
                    CutDraw.stroke(0xFFFFFFFF.toInt(), 3f * d).also { it.alpha = (220 * flash).toInt() }
                )
            }
        }
    }
}

/** 2. A red orbital laser sweeps across the middle and the two halves slide apart vertically. */
private class LaserHorizon(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1000, a, s, act, fin, actionAt = 0.35f) {

    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val charge = CutDraw.seg(t, 0f, 0.22f)
        val fire = CutDraw.seg(t, 0.22f, 0.36f)
        val split = CutDraw.easeIn(CutDraw.seg(t, 0.36f, 0.9f))
        val fade = CutDraw.seg(t, 0.75f, 1f)
        val w = snap.width
        val h = snap.height
        val alpha = (255 * (1f - fade)).toInt().coerceIn(0, 255)

        // targeting reticle flickers on the card during charge
        if (charge > 0f && fire <= 0f) {
            val c = 0xFFFF3355.toInt()
            val bx1 = snap.cx - w * 0.55f
            val bx2 = snap.cx + w * 0.55f
            val by = snap.cy
            val L = 22f * d
            val p = CutDraw.stroke(c, 2.5f * d).also { it.alpha = (180 + 75 * kotlin.math.sin(t * 60f)).toInt().coerceIn(0, 255) }
            canvas.drawLine(bx1, by, bx1 + L, by, p); canvas.drawLine(bx1, by, bx1, by - L, p)
            canvas.drawLine(bx2, by, bx2 - L, by, p); canvas.drawLine(bx2, by, bx2, by - L, p)
            canvas.drawLine(bx1, by, bx1 + L, by, p); canvas.drawLine(bx1, by, bx1, by + L, p)
            canvas.drawLine(bx2, by, bx2 - L, by, p); canvas.drawLine(bx2, by, bx2, by + L, p)
            canvas.drawCircle(snap.cx, snap.cy, w * 0.08f * charge, CutDraw.stroke(c, 2f * d).also { it.alpha = (200 * charge).toInt() })
        }

        if (fire <= 0f) {
            drawCard(canvas, snap.cx, snap.cy)
        } else {
            val top = CutDraw.halfPlane(w, h, 0f, 0f, w, 0f, true)
            val bottom = CutDraw.halfPlane(w, h, 0f, 0f, w, 0f, false)
            val sep = split * h * 0.95f
            drawCardPiece(canvas, top, snap.cx, snap.cy - sep, rot = -split * 9f, alpha = alpha)
            drawCardPiece(canvas, bottom, snap.cx, snap.cy + sep, rot = split * 11f, alpha = alpha)
            // glowing molten edges along the cut
            if (fade < 1f) {
                val e1 = CutDraw.stroke(0xFFFF6B35.toInt(), 5f * d).also { it.alpha = (240 * (1f - fade)).toInt() }
                canvas.drawLine(snap.cx - w / 2f, snap.cy - sep + 2f * d, snap.cx + w / 2f, snap.cy - sep + 2f * d, e1)
                canvas.drawLine(snap.cx - w / 2f, snap.cy + sep - 2f * d, snap.cx + w / 2f, snap.cy + sep - 2f * d, e1)
            }
        }

        // laser bar flashes across the full width at the moment of fire
        val beamA = if (fire > 0f) (1f - CutDraw.seg(t, 0.36f, 0.58f)).coerceIn(0f, 1f) else 0f
        if (beamA > 0f) {
            val grow = CutDraw.seg(t, 0.22f, 0.3f)
            val bw = canvas.width * grow
            canvas.drawRect(snap.cx - bw / 2f, snap.cy - 16f * d, snap.cx + bw / 2f, snap.cy + 16f * d, CutDraw.fill(0xFFFF3355.toInt(), (120 * beamA).toInt()))
            canvas.drawRect(snap.cx - bw / 2f, snap.cy - 5f * d, snap.cx + bw / 2f, snap.cy + 5f * d, CutDraw.fill(0xFFFFFFFF.toInt(), (255 * beamA).toInt()))
            // embers
            for (i in 0 until 14) {
                val ex = snap.cx - bw / 2f + (i / 14f) * bw
                val ey = snap.cy + kotlin.math.sin(i * 2.7f) * 22f * d * (1f - beamA)
                canvas.drawCircle(ex, ey, 2.5f * d, CutDraw.fill(0xFFFFA24D.toInt(), (220 * beamA).toInt()))
            }
        }
        // drone above firing down
        if (beamA > 0f || fire <= 0f) {
            val dy = CutDraw.lerp(-40f * d, 44f * d, charge)
            canvas.drawRoundRect(RectF(snap.cx - 26f * d, dy - 10f * d, snap.cx + 26f * d, dy + 10f * d), 8f * d, 8f * d, CutDraw.fill(0xFF2B2F3A.toInt()))
            canvas.drawCircle(snap.cx - 30f * d, dy, 7f * d, CutDraw.fill(0xFF3D4454.toInt()))
            canvas.drawCircle(snap.cx + 30f * d, dy, 7f * d, CutDraw.fill(0xFF3D4454.toInt()))
            canvas.drawCircle(snap.cx, dy + 12f * d, (4f + charge * 3f) * d, CutDraw.fill(0xFFFF3355.toInt(), if (fire > 0f && beamA <= 0f) 0 else 255))
        }
    }
}

/** 3. An energy blade drops straight down the centre, splitting the card left and right. */
private class LightsaberCleave(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1050, a, s, act, fin, actionAt = 0.32f) {

    private val plasma = 0xFF35C8FF.toInt()
    private val core = 0xFFE8FAFF.toInt()

    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val ignite = CutDraw.seg(t, 0f, 0.14f)
        val cut = CutDraw.easeInOut(CutDraw.seg(t, 0.12f, 0.34f))
        val split = CutDraw.easeIn(CutDraw.seg(t, 0.34f, 0.9f))
        val fade = CutDraw.seg(t, 0.74f, 1f)
        val w = snap.width
        val h = snap.height
        val alpha = (255 * (1f - fade)).toInt().coerceIn(0, 255)

        if (cut <= 0f) {
            drawCard(canvas, snap.cx, snap.cy)
        } else {
            val left = CutDraw.halfPlane(w, h, 0f, -h, 0f, h, true)
            val right = CutDraw.halfPlane(w, h, 0f, -h, 0f, h, false)
            val sep = split * w * 0.72f
            drawCardPiece(canvas, left, snap.cx - sep, snap.cy + split * split * h * 0.4f, rot = -split * 18f, alpha = alpha)
            drawCardPiece(canvas, right, snap.cx + sep, snap.cy + split * split * h * 0.4f, rot = split * 22f, alpha = alpha)
            // burned glowing edges
            if (fade < 1f) {
                val glowP = CutDraw.stroke(plasma, 6f * d).also { it.alpha = (220 * (1f - fade)).toInt() }
                val edgeL = cut * h
                canvas.drawLine(snap.cx - sep - 2f * d, snap.cy - edgeL / 2f, snap.cx - sep - 2f * d, snap.cy + edgeL / 2f, glowP)
                canvas.drawLine(snap.cx + sep + 2f * d, snap.cy - edgeL / 2f, snap.cx + sep + 2f * d, snap.cy + edgeL / 2f, glowP)
            }
        }

        // blade descends from top to bottom through the card
        val bladeTip = CutDraw.lerp(snap.cy - h * 1.1f, snap.cy + h * 1.15f, cut)
        if (t < 0.48f) {
            val x = snap.cx
            val top = snap.cy - h * 1.25f
            val out = if (t > 0.36f) 1f - CutDraw.seg(t, 0.36f, 0.48f) else 1f
            val outer = CutDraw.stroke(plasma, (20f * ignite) * d)
            outer.alpha = (150 * out).toInt().coerceIn(0, 150)
            canvas.drawLine(x, top, x, bladeTip, outer)
            canvas.drawLine(x, top, x, bladeTip, CutDraw.stroke(core, (7f * ignite) * d).also { it.alpha = (255 * out).toInt() })
            // hilt stays above the card
            canvas.drawRoundRect(RectF(x - 8f * d, top - 56f * d, x + 8f * d, top - 4f * d), 5f * d, 5f * d,
                CutDraw.fill(0xFF2B2F3A.toInt(), (255 * out).toInt()))
            canvas.drawRect(x - 10f * d, top - 12f * d, x + 10f * d, top, CutDraw.fill(0xFF8E9AAF.toInt(), (255 * out).toInt()))
            // sparks where the blade bites the card
            if (cut in 0.05f..0.98f) {
                for (i in 0 until 8) {
                    val ang = Math.toRadians((i * 45f + t * 500f).toDouble())
                    val r = (10f + 26f * ((i * 0.37f) % 1f)) * d
                    canvas.drawCircle(x + kotlin.math.cos(ang).toFloat() * r, bladeTip + kotlin.math.sin(ang).toFloat() * r,
                        2.4f * d, CutDraw.fill(core, 220))
                }
            }
        }
        // thin plasma residue line
        val residue = if (t >= 0.3f) (1f - CutDraw.seg(t, 0.3f, 0.62f)) else 0f
        if (residue > 0f) {
            canvas.drawLine(snap.cx, snap.cy - h * 0.6f, snap.cx, snap.cy + h * 0.6f,
                CutDraw.stroke(plasma, 4f * d).also { it.alpha = (180 * residue).toInt() })
        }
    }
}

/** 4. A chainsaw rips through horizontally, shredding the card into vertical strips with sawdust. */
private class ChainsawRip(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1200, a, s, act, fin, actionAt = 0.26f) {

    private val strips = 6

    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val cut = CutDraw.easeInOut(CutDraw.seg(t, 0.05f, 0.42f))
        val fall = CutDraw.easeIn(CutDraw.seg(t, 0.4f, 0.94f))
        val fade = CutDraw.seg(t, 0.78f, 1f)
        val w = snap.width
        val h = snap.height
        val alpha = (255 * (1f - fade)).toInt().coerceIn(0, 255)

        // blades cut from right to left; the already-cut right side has separated
        val cutX = CutDraw.lerp(snap.cx + w / 2f, snap.cx - w / 2f, cut)
        // uncut piece of the card on the left of the cut line
        if (cut < 1f) {
            val intact = CutDraw.halfPlane(w, h, 0f, 0f, -1f, 0f, false)
            drawCardPiece(canvas, intact, snap.cx, snap.cy)
        }
        // strips already severed fall one after another
        for (i in 0 until strips) {
            val x1 = -w / 2f + (i.toFloat() / strips) * w
            val x2 = -w / 2f + ((i + 1).toFloat() / strips) * w
            val stripRightEdge = snap.cx + x2
            if (stripRightEdge <= cutX) continue
            val stripPath = Path().apply { addRect(RectF(x1, -h / 2f, x2, h / 2f), Path.Direction.CW) }
            val delay = i / strips.toFloat()
            val localFall = CutDraw.easeIn(CutDraw.seg(t, 0.38f + delay * 0.25f, 0.9f))
            val rot = if (i % 2 == 0) 1f else -1f
            drawCardPiece(
                canvas, stripPath,
                snap.cx + (x1 + x2) / 2f + rot * localFall * 18f * d,
                snap.cy + localFall * localFall * h * 1.5f,
                rot = rot * localFall * 40f,
                alpha = alpha
            )
        }

        // chainsaw bar and spinning chain
        if (t < 0.62f) {
            val out = if (t > 0.44f) 1f - CutDraw.seg(t, 0.44f, 0.62f) else 1f
            val sawX = cutX + 10f * d
            val sawY = snap.cy + kotlin.math.sin(t * 40f) * 2.5f * d
            // engine body to the right of the bar
            canvas.drawRoundRect(RectF(sawX + w * 0.5f, sawY - 34f * d, sawX + w * 0.5f + 92f * d, sawY + 34f * d), 14f * d, 14f * d,
                CutDraw.fill(0xFFE8452C.toInt(), (255 * out).toInt()))
            canvas.drawRoundRect(RectF(sawX + w * 0.5f + 18f * d, sawY - 44f * d, sawX + w * 0.5f + 56f * d, sawY - 22f * d), 8f * d, 8f * d,
                CutDraw.fill(0xFF2B2F3A.toInt(), (255 * out).toInt()))
            // bar
            canvas.drawRoundRect(RectF(sawX, sawY - 15f * d, sawX + w * 0.55f, sawY + 15f * d), 14f * d, 14f * d,
                CutDraw.fill(0xFF9AA6B5.toInt(), (255 * out).toInt()))
            // chain teeth running along the bar
            val teeth = 14
            for (i in 0 until teeth) {
                val f = ((i / teeth.toFloat()) + t * 3f) % 1f
                val tx = sawX + 10f * d + f * (w * 0.55f - 20f * d)
                canvas.drawRect(tx, sawY - 21f * d, tx + 7f * d, sawY - 13f * d, CutDraw.fill(0xFF333A45.toInt(), (255 * out).toInt()))
                canvas.drawRect(tx, sawY + 13f * d, tx + 7f * d, sawY + 21f * d, CutDraw.fill(0xFF333A45.toInt(), (255 * out).toInt()))
            }
            // hot orange contact glow where the chain bites
            canvas.drawCircle(cutX, sawY, 18f * d, CutDraw.fill(0xFFFF9F1C.toInt(), (120 * out).toInt()))
            canvas.drawCircle(cutX, sawY, 7f * d, CutDraw.fill(0xFFFFF3A3.toInt(), (230 * out).toInt()))
        }

        // sawdust particles spraying away
        val dust = CutDraw.seg(t, 0.08f, 0.9f)
        if (dust > 0f && dust < 1f) {
            for (i in 0 until 24) {
                val seed = i * 1.37f
                val born = CutDraw.seg(t, 0.06f + (i % 8) * 0.03f, 0.9f)
                if (born <= 0f) continue
                val angle = -0.2f + ((seed % 1f) - 0.5f) * 2.6f
                val speed = (60f + (seed * 37f) % 110f) * d
                val px = snap.cx + ((i % 6) - 2.5f) * w / 6f + kotlin.math.cos(angle) * speed * born * 2.2f
                val py = snap.cy + kotlin.math.sin(angle) * speed * born + born * born * 140f * d
                canvas.drawRect(px, py, px + 4f * d, py + 3f * d, CutDraw.fill(if (i % 2 == 0) 0xFFD9A441.toInt() else 0xFFFFE08A.toInt(), (220 * (1f - born)).toInt()))
            }
        }
    }
}

/** 5. Giant shears clamp in from the right, snip the card in half and the halves slide apart. */
private class GiantScissors(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1100, a, s, act, fin, actionAt = 0.32f) {

    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val approach = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.2f))
        val snip = CutDraw.easeIn(CutDraw.seg(t, 0.18f, 0.34f))
        val pry = CutDraw.seg(t, 0.34f, 0.46f)
        val fall = CutDraw.easeIn(CutDraw.seg(t, 0.38f, 0.92f))
        val fade = CutDraw.seg(t, 0.76f, 1f)
        val w = snap.width
        val h = snap.height
        val alpha = (255 * (1f - fade)).toInt().coerceIn(0, 255)
        val closed = t >= 0.32f

        if (!closed) {
            drawCard(canvas, snap.cx, snap.cy)
        } else {
            val top = CutDraw.halfPlane(w, h, 0f, 0f, w, 0f, true)
            val bottom = CutDraw.halfPlane(w, h, 0f, 0f, w, 0f, false)
            val sep = fall * h * 0.85f
            drawCardPiece(canvas, top, snap.cx - fall * 24f * d, snap.cy - sep, rot = -fall * 12f, alpha = alpha)
            drawCardPiece(canvas, bottom, snap.cx + fall * 26f * d, snap.cy + sep, rot = fall * 15f, alpha = alpha)
        }

        // shears: two long steel blades pivoting around a screw at the right
        val pivotX = CutDraw.lerp(snap.cx + w * 1.4f, snap.cx + w * 0.55f, approach)
        val pivotY = snap.cy
        // opening angle: wide when approaching, slams shut, pries open while falling
        val openDeg = CutDraw.lerp(26f, 0f, snip) + pry * 22f
        val bladeLen = w * 1.15f
        val vanish = if (t > 0.5f) 1f - CutDraw.seg(t, 0.5f, 0.8f) else 1f
        val bladeCol = 0xFFC6D2E0.toInt()
        val edgeCol = 0xFF6E7D90.toInt()
        val handleCol = 0xFFD93A4A.toInt()

        for (sgn in intArrayOf(-1, 1)) {
            canvas.save()
            canvas.translate(pivotX, pivotY)
            canvas.rotate(sgn * openDeg)
            val blade = Path()
            blade.moveTo(0f, -10f * d)
            blade.lineTo(-bladeLen, sgn * 6f * d)
            blade.lineTo(-bladeLen - 6f * d, sgn * 26f * d)
            blade.lineTo(0f, 12f * d)
            blade.close()
            val bp = CutDraw.fill(bladeCol, (255 * vanish).toInt())
            canvas.drawPath(blade, bp)
            canvas.drawLine(0f, -9f * d, -bladeLen, sgn * 6f * d, CutDraw.stroke(edgeCol, 2.2f * d).also { it.alpha = (255 * vanish).toInt() })
            // handle loop going right
            canvas.drawOval(RectF(20f * d, sgn * 16f * d - 20f * d, 120f * d, sgn * 16f * d + 20f * d),
                CutDraw.stroke(handleCol, 9f * d).also { it.alpha = (255 * vanish).toInt() })
            canvas.restore()
        }
        // pivot screw
        canvas.drawCircle(pivotX, pivotY, 11f * d, CutDraw.fill(0xFF454F5E.toInt(), (255 * vanish).toInt()))
        canvas.drawCircle(pivotX, pivotY, 4f * d, CutDraw.fill(0xFFB8C4D4.toInt(), (255 * vanish).toInt()))

        // snip flash at the cut line
        val fl = if (t >= 0.31f) 1f - CutDraw.seg(t, 0.31f, 0.5f) else 0f
        if (fl > 0f) {
            canvas.drawLine(snap.cx + w / 2f, snap.cy, snap.cx - w * 0.6f * fl, snap.cy,
                CutDraw.stroke(0xFFFFFFFF.toInt(), 5f * d).also { it.alpha = (230 * fl).toInt() })
            CutDraw.sparkle(canvas, snap.cx, snap.cy, w * 0.22f * fl, 0xFFFFFFFF.toInt(), (255 * fl).toInt())
        }
    }
}

/** 6. A storm of shuriken crosses the card at angles, shredding it into diagonal strips. */
private class ShurikenShred(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1150, a, s, act, fin, actionAt = 0.3f) {

    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val w = snap.width
        val h = snap.height
        val pass1 = CutDraw.easeInOut(CutDraw.seg(t, 0.04f, 0.34f))
        val shred = CutDraw.easeIn(CutDraw.seg(t, 0.3f, 0.92f))
        val fade = CutDraw.seg(t, 0.74f, 1f)
        val alpha = (255 * (1f - fade)).toInt().coerceIn(0, 255)

        // three diagonal cuts produce four slanted lanes
        val slices = 4
        if (t < 0.22f) {
            drawCard(canvas, snap.cx, snap.cy)
        } else {
            for (i in 0 until slices) {
                val a1 = -h / 2f + (i.toFloat() / slices) * h
                val a2 = -h / 2f + ((i + 1).toFloat() / slices) * h
                // parallelogram lane defined in card-local coords (slanted by w/2 over h)
                val lane = Path().apply {
                    moveTo(-w / 2f + (a1 + h / 2f) * 0.5f, a1)
                    lineTo(w / 2f + (a1 + h / 2f) * 0.5f, a1)
                    lineTo(w / 2f + (a2 + h / 2f) * 0.5f, a2)
                    lineTo(-w / 2f + (a2 + h / 2f) * 0.5f, a2)
                    close()
                }
                val delay = (i / slices.toFloat()) * 0.22f
                val local = CutDraw.easeIn(CutDraw.seg(t, 0.28f + delay, 0.9f))
                val dirX = if (i % 2 == 0) -1f else 1f
                drawCardPiece(
                    canvas, lane,
                    snap.cx + dirX * local * w * 0.32f * (i + 1),
                    snap.cy + local * local * h * 1.1f + (i - 1.5f) * local * 26f * d,
                    rot = dirX * local * 50f,
                    alpha = alpha
                )
            }
        }

        // flying shuriken: pass 1 diagonal, pass 2 opposite diagonal
        fun shuriken(cx: Float, cy: Float, rot: Float, size: Float, a: Int) {
            val star = Path()
            val points = 4
            for (k in 0 until points * 2) {
                val ang = Math.toRadians((rot + k * 180f / points).toDouble())
                val r = if (k % 2 == 0) size else size * 0.36f
                val x = cx + kotlin.math.cos(ang).toFloat() * r
                val y = cy + kotlin.math.sin(ang).toFloat() * r
                if (k == 0) star.moveTo(x, y) else star.lineTo(x, y)
            }
            star.close()
            canvas.drawPath(star, CutDraw.fill(0xFF2B2F3A.toInt(), a))
            canvas.drawPath(star, CutDraw.stroke(0xFFB8C4D4.toInt(), 2f * d).also { it.alpha = a })
            canvas.drawCircle(cx, cy, size * 0.15f, CutDraw.fill(0xFFB8C4D4.toInt(), a))
        }

        val diag = Math.hypot(w.toDouble(), h.toDouble()).toFloat() * 0.7f
        if (pass1 < 1f) {
            val x = CutDraw.lerp(snap.cx - diag, snap.cx + diag, pass1)
            val y = CutDraw.lerp(snap.cy - diag * 0.6f, snap.cy + diag * 0.6f, pass1)
            shuriken(x, y, t * 2200f, 26f * d, 255)
            // motion blur afterimages
            for (k in 1..2) {
                val bx = CutDraw.lerp(snap.cx - diag, snap.cx + diag, (pass1 - k * 0.04f).coerceAtLeast(0f))
                val by = CutDraw.lerp(snap.cy - diag * 0.6f, snap.cy + diag * 0.6f, (pass1 - k * 0.04f).coerceAtLeast(0f))
                shuriken(bx, by, t * 2200f - k * 30f, 26f * d * (1f - k * 0.3f), 60)
            }
        }
        val pass2 = CutDraw.easeInOut(CutDraw.seg(t, 0.1f, 0.42f))
        if (pass2 < 1f) {
            val x = CutDraw.lerp(snap.cx + diag, snap.cx - diag, pass2)
            val y = CutDraw.lerp(snap.cy - diag * 0.6f, snap.cy + diag * 0.6f, pass2)
            shuriken(x, y, -t * 2400f, 22f * d, 255)
        }
        // slash flashes at the passes
        val fl = 1f - CutDraw.seg(t, 0.24f, 0.5f)
        if (fl > 0f) {
            val p = CutDraw.stroke(0xFFFFFFFF.toInt(), 4f * d).also { it.alpha = (190 * fl).toInt() }
            canvas.drawLine(snap.cx - w * 0.5f, snap.cy - h * 0.32f, snap.cx + w * 0.5f, snap.cy + h * 0.32f, p)
            canvas.drawLine(snap.cx - w * 0.5f, snap.cy + h * 0.32f, snap.cx + w * 0.5f, snap.cy - h * 0.32f,
                CutDraw.stroke(0xFF9AD8FF.toInt(), 3f * d).also { it.alpha = (170 * fl).toInt() })
        }
    }
}

/** 7. A war axe chops straight down, the card splits in two with a shockwave and floor cracks. */
private class BattleAxeDrop(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1150, a, s, act, fin, actionAt = 0.3f) {

    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val w = snap.width
        val h = snap.height
        val swing = CutDraw.easeIn(CutDraw.seg(t, 0.04f, 0.3f))
        val split = CutDraw.easeIn(CutDraw.seg(t, 0.3f, 0.86f))
        val fade = CutDraw.seg(t, 0.72f, 1f)
        val alpha = (255 * (1f - fade)).toInt().coerceIn(0, 255)

        if (t < 0.29f) {
            drawCard(canvas, snap.cx, snap.cy)
        } else {
            val left = CutDraw.halfPlane(w, h, -w, 0f, w, 0f, true)
            val right = CutDraw.halfPlane(w, h, -w, 0f, w, 0f, false)
            val sep = split * w * 0.5f
            drawCardPiece(canvas, left, snap.cx - sep, snap.cy + split * split * h * 0.3f, rot = -split * 16f, alpha = alpha)
            drawCardPiece(canvas, right, snap.cx + sep, snap.cy + split * split * h * 0.3f, rot = split * 19f, alpha = alpha)
            // glowing split seam
            if (fade < 1f) {
                val p = CutDraw.stroke(0xFFFFD166.toInt(), 4f * d).also { it.alpha = (230 * (1f - fade)).toInt() }
                canvas.drawLine(snap.cx - sep, snap.cy - h * 0.55f, snap.cx - sep, snap.cy + h * 0.55f, p)
                canvas.drawLine(snap.cx + sep, snap.cy - h * 0.55f, snap.cx + sep, snap.cy + h * 0.55f, p)
            }
        }

        // axe: shaft + double-bit head, pivoting overhead then slamming down
        val impact = 0.3f
        if (t < 0.62f) {
            val axeX = snap.cx
            val headY = if (t < impact) CutDraw.lerp(snap.cy - h * 2.6f, snap.cy - 6f * d, swing)
            else CutDraw.lerp(snap.cy - 6f * d, snap.cy + h * 1.5f, CutDraw.easeIn(CutDraw.seg(t, 0.36f, 0.62f)))
            val out = if (t > 0.42f) 1f - CutDraw.seg(t, 0.42f, 0.62f) else 1f
            val a255 = (255 * out).toInt().coerceIn(0, 255)
            // shaft
            canvas.drawRect(axeX - 8f * d, headY - h * 1.3f, axeX + 8f * d, headY, CutDraw.fill(0xFF6B4426.toInt(), a255))
            // head: two flared blades
            val head = Path()
            head.moveTo(axeX - 12f * d, headY - 46f * d)
            head.lineTo(axeX - w * 0.38f, headY - 26f * d)
            head.quadTo(axeX - w * 0.48f, headY, axeX - w * 0.38f, headY + 26f * d)
            head.lineTo(axeX - 12f * d, headY + 46f * d)
            head.lineTo(axeX + 12f * d, headY + 46f * d)
            head.lineTo(axeX + w * 0.38f, headY + 26f * d)
            head.quadTo(axeX + w * 0.48f, headY, axeX + w * 0.38f, headY - 26f * d)
            head.lineTo(axeX + 12f * d, headY - 46f * d)
            head.close()
            canvas.drawPath(head, CutDraw.fill(0xFFAAB6C6.toInt(), a255))
            canvas.drawPath(head, CutDraw.stroke(0xFF5C6878.toInt(), 3f * d).also { it.alpha = a255 })
            // bright bevels
            canvas.drawLine(axeX - w * 0.36f, headY - 20f * d, axeX - w * 0.36f, headY + 20f * d, CutDraw.stroke(0xFFE8F0FA.toInt(), 4f * d).also { it.alpha = a255 })
            canvas.drawLine(axeX + w * 0.36f, headY - 20f * d, axeX + w * 0.36f, headY + 20f * d, CutDraw.stroke(0xFFE8F0FA.toInt(), 4f * d).also { it.alpha = a255 })
        }

        // impact shockwave ring + cracks + dust
        val shock = CutDraw.seg(t, 0.29f, 0.62f)
        if (shock > 0f && shock < 1f) {
            val r = w * (0.25f + shock * 0.7f)
            val ring = CutDraw.stroke(0xFFE8F0FA.toInt(), (6f * (1f - shock)) * d)
            ring.alpha = (200 * (1f - shock)).toInt()
            canvas.drawOval(RectF(snap.cx - r, snap.cy - r * 0.35f, snap.cx + r, snap.cy + r * 0.35f), ring)
            for (i in 0 until 6) {
                val ang = -0.4f + i * 0.55f
                val len = r * (0.4f + 0.25f * (i % 2))
                canvas.drawLine(snap.cx, snap.cy, snap.cx + kotlin.math.cos(ang) * len, snap.cy + kotlin.math.sin(ang) * len * 0.4f,
                    CutDraw.stroke(0xFFFFD166.toInt(), 3f * d).also { it.alpha = (200 * (1f - shock)).toInt() })
            }
            for (i in 0 until 10) {
                val ang = Math.toRadians((i * 36f + 15f).toDouble())
                val dist = r * 0.8f
                canvas.drawCircle(snap.cx + kotlin.math.cos(ang).toFloat() * dist, snap.cy + kotlin.math.sin(ang).toFloat() * dist * 0.4f,
                    (3.5f * (1f - shock) + 1.5f) * d, CutDraw.fill(0xFFB8A58A.toInt(), (180 * (1f - shock)).toInt()))
            }
        }
    }
}
