package com.clonew50.ytdl.util.cutscene

import android.app.Activity
import android.graphics.Canvas
import android.graphics.Path
import android.graphics.RectF
import com.clonew50.ytdl.util.cutscene.CutSceneFx.Snapshot
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Giant anime-styled multi-delete scenes drawn over the whole list area:
 * meteor strikes, demon roars, spectral blades, divine winds, dragon breath,
 * shadow legions, celestial seals and thunder judgments. Every variant has a
 * distinct attacker, motion and palette.
 */
object AnimeAreaScenes {
    const val count = 8

    fun create(index: Int, activity: Activity, snap: Snapshot, action: () -> Unit, onFinished: () -> Unit): CardSceneEffect =
        when (index) {
            0 -> MeteorStrike(activity, snap, action, onFinished)
            1 -> DemonMaskRoar(activity, snap, action, onFinished)
            2 -> SusanooCleave(activity, snap, action, onFinished)
            3 -> DivineTornado(activity, snap, action, onFinished)
            4 -> DragonBreath(activity, snap, action, onFinished)
            5 -> ShadowLegion(activity, snap, action, onFinished)
            6 -> CelestialSeal(activity, snap, action, onFinished)
            else -> ThunderJudgment(activity, snap, action, onFinished)
        }
}

private fun grad(deg: Float): Float = (deg * PI / 180.0).toFloat()

/** 0. A burning meteor streaks down from space and detonates over the list, scorching it away. */
internal class MeteorStrike(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1350, a, s, act, fin, actionAt = 0.42f) {

    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val orange = 0xFFF97316.toInt()
        val gold = 0xFFFDE047.toInt()
        val white = 0xFFFFFFFF.toInt()
        val fall = CutDraw.easeIn(CutDraw.seg(t, 0f, 0.4f))
        val blast = CutDraw.seg(t, 0.4f, 0.7f)
        val fade = CutDraw.seg(t, 0.68f, 1f)
        val impactX = snap.cx + snap.width * 0.08f
        val impactY = snap.cy
        val meteorX = CutDraw.lerp(impactX - snap.width * 0.9f, impactX, fall)
        val meteorY = CutDraw.lerp(-snap.height * 1.2f, impactY, fall)

        // burning streak above the falling meteor
        if (t < 0.44f) {
            for (i in 1..6) {
                val ox = meteorX - i * 26f * d * (0.4f + fall)
                val oy = meteorY - i * 34f * d * (0.4f + fall)
                AnimeFx.glow(canvas, ox, oy, (42f - i * 4f) * d, if (i % 2 == 0) orange else gold, (150 - i * 18).coerceAtLeast(0))
            }
            AnimeFx.glow(canvas, meteorX, meteorY, 70f * d, gold, 220)
            canvas.drawCircle(meteorX, meteorY, 26f * d, CutDraw.fill(0xFF431407.toInt(), 255))
            canvas.drawCircle(meteorX, meteorY, 18f * d, CutDraw.fill(white, 240))
        }

        // the list is blown apart from the impact point
        if (blast > 0f) {
            val push = CutDraw.easeOut(blast)
            for (i in 0 until 4) {
                val y1 = -snap.height / 2f + (i / 4f) * snap.height
                val y2 = -snap.height / 2f + ((i + 1) / 4f) * snap.height
                val strip = Path().apply { addRect(RectF(-snap.width / 2f, y1, snap.width / 2f, y2), Path.Direction.CW) }
                val side = if (i % 2 == 0) -1f else 1f
                val dx = side * push * snap.width * (0.45f + (i % 3) * 0.12f)
                val dy = push * snap.height * (0.25f + i * 0.1f)
                val rot = side * push * (18f + i * 6f)
                val alpha = (255 * (1f - CutDraw.seg(blast, 0.4f, 1f))).toInt().coerceIn(0, 255)
                canvas.save()
                canvas.translate(snap.cx + dx, snap.cy + (y1 + y2) / 2f + dy)
                canvas.rotate(rot)
                drawCardPiece(canvas, strip, 0f, 0f, alpha = alpha)
                canvas.restore()
            }
        } else {
            drawCard(canvas, snap.cx, snap.cy, alpha = 255)
        }

        // fireball and shockwave at impact
        if (blast > 0f && blast < 1f) {
            val r = snap.width * (0.08f + CutDraw.easeOut(blast) * 0.85f)
            AnimeFx.glow(canvas, impactX, impactY, r * 1.4f, orange, (220 * (1f - blast)).toInt())
            AnimeFx.ring(canvas, impactX, impactY, r, gold, (9f * (1f - blast) + 2f) * d, (230 * (1f - blast)).toInt())
            AnimeFx.ring(canvas, impactX, impactY, r * 1.3f, white, 3f * d * (1f - blast), (180 * (1f - blast)).toInt())
            for (i in 0 until 14) {
                val ang = grad(i * 25.7f + 12f)
                val fl = r * (0.5f + 0.35f * sin(i * 1.9f + t * 14f))
                val bx = impactX + cos(ang) * r * 0.45f
                val by = impactY + sin(ang) * r * 0.45f + 20f * d
                AnimeFx.flame(canvas, bx, by, 18f * d, fl * 0.55f, if (i % 2 == 0) orange else gold,
                    (210 * (1f - blast)).toInt(), seed = i * 2.3f + t * 7f)
            }
            AnimeFx.explosionShards(canvas, impactX, impactY, 18, r * 1.15f, gold, 1f - blast)
            if (blast < 0.45f) AnimeFx.flash(canvas, 0xFFFFF7ED.toInt(), (220 * (1f - blast / 0.45f)).toInt())
        }
        AnimeFx.embers(canvas, snap.cx, snap.cy, 24, snap.width * 0.85f, CutDraw.seg(t, 0.4f, 1f), orange,
            (220 * (1f - fade)).toInt(), seed = 5f)
        if (fade > 0f) canvas.drawRect(0f, 0f, canvas.width.toFloat(), canvas.height.toFloat(),
            CutDraw.fill(0xFF1C0A02.toInt(), (140 * fade).toInt().coerceIn(0, 140)))
    }
}

/** 1. A colossal spectral demon mask materializes behind the list and roars it into oblivion. */
internal class DemonMaskRoar(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1300, a, s, act, fin, actionAt = 0.46f) {

    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val violet = 0xFF7C3AED.toInt()
        val crimson = 0xFFDC2626.toInt()
        val bone = 0xFFF5F0E6.toInt()
        val appear = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.32f))
        val roar = CutDraw.seg(t, 0.32f, 0.5f)
        val blow = CutDraw.easeOut(CutDraw.seg(t, 0.42f, 0.86f))
        val fade = 1f - CutDraw.seg(t, 0.76f, 1f)
        val mcx = snap.cx
        val mcy = snap.cy - snap.height * 0.08f
        val maskR = snap.width * 0.34f * appear

        // dark aura behind the mask
        AnimeFx.glow(canvas, mcx, mcy, snap.width * (0.4f + appear * 0.5f), violet, (170 * appear * fade).toInt().coerceIn(0, 170))
        AnimeFx.aura(canvas, mcx, mcy, snap.width * 0.45f, snap.height * 0.55f, violet, (170 * fade).toInt(), t, count = 10)

        // the list gets blown outward by the shock roar
        if (roar > 0f) {
            val alpha = (255 * (1f - CutDraw.seg(t, 0.4f, 0.78f))).toInt().coerceIn(0, 255)
            canvas.save()
            canvas.translate(mcx, mcy)
            canvas.scale(1f + blow * 0.55f, 1f + blow * 0.4f)
            canvas.rotate(blow * 8f)
            drawCard(canvas, 0f, 0f, alpha = alpha)
            canvas.restore()
            // shock rings blasting from the mouth
            for (i in 0 until 5) {
                val p = CutDraw.seg(t, 0.34f + i * 0.05f, 0.82f)
                if (p <= 0f || p >= 1f) continue
                val r = snap.width * (0.15f + CutDraw.easeOut(p) * (0.9f + i * 0.12f))
                AnimeFx.ring(canvas, mcx, mcy + 10f * d, r, if (i % 2 == 0) crimson else bone, (7f - i) * d * (1f - p),
                    (220 * (1f - p)).toInt(), 0.72f)
            }
        } else {
            drawCard(canvas, snap.cx, snap.cy, alpha = 255)
        }

        // spectral demon mask (two horns, slit eyes, fanged mouth)
        if (appear > 0f && fade > 0f) {
            val a = (255 * fade).toInt().coerceIn(0, 255)
            // horns
            for (side in intArrayOf(-1, 1)) {
                val horn = Path()
                horn.moveTo(mcx + side * maskR * 0.55f, mcy - maskR * 0.45f)
                horn.quadTo(mcx + side * maskR * 0.95f, mcy - maskR * 1.2f, mcx + side * maskR * 1.3f, mcy - maskR * 1.7f)
                horn.quadTo(mcx + side * maskR * 0.85f, mcy - maskR * 0.85f, mcx + side * maskR * 0.8f, mcy - maskR * 0.2f)
                horn.close()
                canvas.drawPath(horn, CutDraw.fill(bone, (a * 0.9f).toInt().coerceIn(0, 255)))
                canvas.drawPath(horn, CutDraw.stroke(violet, 3f * d).also { it.alpha = a })
            }
            // mask face plate
            val face = Path()
            face.moveTo(mcx - maskR * 0.75f, mcy - maskR * 0.5f)
            face.quadTo(mcx, mcy - maskR * 0.9f, mcx + maskR * 0.75f, mcy - maskR * 0.5f)
            face.quadTo(mcx + maskR * 0.9f, mcy + maskR * 0.35f, mcx, mcy + maskR * 0.85f)
            face.quadTo(mcx - maskR * 0.9f, mcy + maskR * 0.35f, mcx - maskR * 0.75f, mcy - maskR * 0.5f)
            face.close()
            canvas.drawPath(face, CutDraw.fill(0xFF1E1233.toInt(), a))
            canvas.drawPath(face, CutDraw.stroke(bone, 4f * d).also { it.alpha = a })
            // glowing slit eyes
            for (side in intArrayOf(-1, 1)) {
                val eye = Path()
                eye.moveTo(mcx + side * maskR * 0.16f, mcy - maskR * 0.08f)
                eye.lineTo(mcx + side * maskR * 0.52f, mcy - maskR * 0.3f)
                eye.lineTo(mcx + side * maskR * 0.44f, mcy - maskR * 0.02f)
                eye.close()
                canvas.drawPath(eye, CutDraw.fill(crimson, a))
                AnimeFx.glow(canvas, mcx + side * maskR * 0.36f, mcy - maskR * 0.16f, maskR * 0.24f, crimson, (170 * fade).toInt())
            }
            // mouth opens as the roar builds
            val open = CutDraw.easeOut(CutDraw.seg(t, 0.28f, 0.5f)) * (1f - CutDraw.seg(t, 0.82f, 1f))
            if (open > 0.02f) {
                val mw = maskR * 0.52f
                val mh = maskR * 0.42f * open
                canvas.drawOval(RectF(mcx - mw, mcy + maskR * 0.18f, mcx + mw, mcy + maskR * 0.18f + mh * 2f),
                    CutDraw.fill(0xFF06020C.toInt(), a))
                // fangs
                for (i in -2..2) {
                    val fx = mcx + i * mw * 0.36f
                    val tooth = Path()
                    tooth.moveTo(fx - mw * 0.14f, mcy + maskR * 0.2f)
                    tooth.lineTo(fx, mcy + maskR * 0.2f + mh * 0.9f)
                    tooth.lineTo(fx + mw * 0.14f, mcy + maskR * 0.2f)
                    tooth.close()
                    canvas.drawPath(tooth, CutDraw.fill(bone, a))
                }
                AnimeFx.glow(canvas, mcx, mcy + maskR * 0.35f, maskR * (0.3f + open * 0.5f), crimson, (190 * open * fade).toInt())
            }
            if (t in 0.3f..0.56f) {
                val fl = 1f - CutDraw.seg(t, 0.3f, 0.56f)
                AnimeFx.flash(canvas, 0xFFF3E8FF.toInt(), (170 * fl).toInt())
            }
        }
    }
}

/** 2. A towering spectral warrior raises a colossal blade and cleaves the entire list in one diagonal cut. */
internal class SusanooCleave(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1300, a, s, act, fin, actionAt = 0.5f) {

    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val cyan = 0xFF38BDF8.toInt()
        val violet = 0xFFA855F7.toInt()
        val white = 0xFFFFFFFF.toInt()
        val rise = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.3f))
        val swing = CutDraw.easeIn(CutDraw.seg(t, 0.32f, 0.5f))
        val slide = CutDraw.easeIn(CutDraw.seg(t, 0.5f, 0.92f))
        val fade = 1f - CutDraw.seg(t, 0.78f, 1f)

        // spectral warrior silhouette towering behind the list
        if (rise > 0f && t < 0.78f) {
            val a = (190 * rise * (1f - CutDraw.seg(t, 0.68f, 0.78f))).toInt().coerceIn(0, 190)
            val sx = snap.cx + snap.width * 0.28f
            val sy = snap.cy - snap.height * 0.25f
            val sh = snap.height * 1.05f
            AnimeFx.glow(canvas, sx, sy, sh * 0.9f, violet, (130 * a / 190))
            // torso + shoulder plates
            val body = Path()
            body.moveTo(sx - sh * 0.22f, sy + sh * 0.35f)
            body.lineTo(sx - sh * 0.26f, sy - sh * 0.05f)
            body.lineTo(sx - sh * 0.12f, sy - sh * 0.22f)
            body.lineTo(sx + sh * 0.12f, sy - sh * 0.22f)
            body.lineTo(sx + sh * 0.3f, sy - sh * 0.06f)
            body.lineTo(sx + sh * 0.22f, sy + sh * 0.35f)
            body.close()
            canvas.drawPath(body, CutDraw.fill(0xFF1E1B4B.toInt(), a))
            canvas.drawPath(body, CutDraw.stroke(cyan, 4f * d).also { it.alpha = a })
            // horned helm
            val helm = Path()
            helm.moveTo(sx - sh * 0.1f, sy - sh * 0.24f)
            helm.lineTo(sx, sy - sh * 0.42f)
            helm.lineTo(sx + sh * 0.1f, sy - sh * 0.24f)
            helm.close()
            canvas.drawPath(helm, CutDraw.fill(0xFF0F172A.toInt(), a))
            canvas.drawPath(helm, CutDraw.stroke(cyan, 3.5f * d).also { it.alpha = a })
            for (side in intArrayOf(-1, 1)) {
                val ang = grad(-60f + side * 22f)
                val hx = sx + side * sh * 0.08f
                val hy = sy - sh * 0.3f
                canvas.drawLine(hx, hy, hx + cos(ang) * sh * 0.22f * side, hy + sin(ang) * sh * 0.22f,
                    CutDraw.stroke(white, 4f * d).also { it.alpha = a })
            }
            // glowing visor
            canvas.drawRect(sx - sh * 0.07f, sy - sh * 0.32f, sx + sh * 0.07f, sy - sh * 0.29f,
                CutDraw.fill(white, ((255f * a / 190) * rise).toInt().coerceIn(0, 255)))
            // arm + blade raised diagonally, then swung down
            val shoulderX = sx - sh * 0.22f
            val shoulderY = sy - sh * 0.04f
            val swingAng = CutDraw.lerp(-125f, 40f, swing)
            val reach = sh * 0.85f
            val bx = shoulderX + cos(grad(swingAng)) * reach
            val by = shoulderY + sin(grad(swingAng)) * reach
            AnimeFx.blade(canvas, shoulderX, shoulderY, bx, by, 16f * d, cyan, a)
            // blade trail arc during the swing
            if (swing > 0f && swing < 1f) {
                AnimeFx.slashArc(canvas, shoulderX, shoulderY, reach, swingAng - 90f, 150f, 22f * d, cyan,
                    (230 * (1f - swing * 0.4f)).toInt())
                AnimeFx.slashArc(canvas, shoulderX, shoulderY, reach * 0.9f, swingAng - 80f, 110f, 10f * d, white,
                    (220 * (1f - swing * 0.4f)).toInt())
            }
        }

        // the list is split into two halves along the diagonal cut and they slide apart
        val cutAng = -32f
        val nx = cos(grad(cutAng + 90f))
        val ny = sin(grad(cutAng + 90f))
        if (t < 0.42f) {
            drawCard(canvas, snap.cx, snap.cy, alpha = 255)
        } else {
            val alpha = (255 * (1f - CutDraw.seg(t, 0.72f, 1f))).toInt().coerceIn(0, 255)
            for (side in intArrayOf(-1, 1)) {
                val half = CutDraw.halfPlane(snap.width + 40f, snap.height + 40f, 0f, 0f,
                    cos(grad(cutAng)) * 100f, sin(grad(cutAng)) * 100f, keepLeft = side < 0)
                val off = slide * snap.width * 0.42f
                val dx = side * nx * off
                val dy = side * ny * off + slide * slide * snap.height * 0.22f
                val rot = side * slide * 9f
                canvas.save()
                canvas.translate(snap.cx + dx, snap.cy + dy)
                canvas.rotate(rot)
                drawCardPiece(canvas, half, 0f, 0f, alpha = alpha)
                canvas.restore()
            }
            // glowing cut seam
            val seam = 1f - CutDraw.seg(t, 0.44f, 0.62f)
            if (seam > 0f) {
                val half = snap.width * 0.9f
                AnimeFx.slashLine(canvas, snap.cx - cos(grad(cutAng)) * half, snap.cy - sin(grad(cutAng)) * half,
                    snap.cx + cos(grad(cutAng)) * half, snap.cy + sin(grad(cutAng)) * half,
                    (7f * seam + 1f) * d, white, (240 * seam).toInt())
            }
        }

        if (t in 0.46f..0.62f) {
            val fl = 1f - CutDraw.seg(t, 0.46f, 0.62f)
            AnimeFx.flash(canvas, 0xFFE0F2FE.toInt(), (150 * fl).toInt())
        }
        AnimeFx.sparks(canvas, snap.cx, snap.cy, 20, snap.width * 0.7f * CutDraw.seg(t, 0.46f, 0.9f), cyan,
            (220 * (1f - fade)).toInt(), seed = 3f)
    }
}

/** 3. A divine wind spirals up under the list, spins it like a top and flings it into the sky. */
internal class DivineTornado(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1350, a, s, act, fin, actionAt = 0.42f) {

    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val teal = 0xFF2DD4BF.toInt()
        val white = 0xFFF0FDFA.toInt()
        val swirl = CutDraw.easeInOut(CutDraw.seg(t, 0f, 0.4f))
        val lift = CutDraw.easeIn(CutDraw.seg(t, 0.36f, 0.94f))
        val fade = 1f - CutDraw.seg(t, 0.82f, 1f)
        val baseY = snap.cy + snap.height * 0.55f
        val topY = snap.cy - snap.height * 0.9f

        // funnel body made of stacked rotating ellipses
        if (t < 0.86f) {
            val funnelH = snap.height * (1.1f + 0.6f * swirl)
            for (i in 0 until 14) {
                val f = i / 13f
                val yy = baseY - f * funnelH
                val rw = snap.width * (0.55f - f * 0.42f) * (0.35f + 0.65f * swirl)
                val al = (120 * swirl * (1f - CutDraw.seg(t, 0.72f, 0.86f)) * (1f - f * 0.3f)).toInt().coerceIn(0, 120)
                AnimeFx.ring(canvas, snap.cx + sin(t * 10f + i * 0.6f) * 14f * d, yy, rw, if (i % 2 == 0) teal else white,
                    (4f - f * 2f) * d, al, squashY = 0.24f)
            }
            // swirling debris streaks
            for (i in 0 until 16) {
                val f = ((t * 2.2f + i * 0.17f) % 1f)
                val ang = grad(i * 37f + t * 480f)
                val yy = baseY - f * funnelH
                val rw = snap.width * (0.5f - f * 0.38f)
                val px = snap.cx + cos(ang) * rw
                val py = yy + sin(ang) * rw * 0.24f
                AnimeFx.slashLine(canvas, px, py, px - sin(ang) * 30f * d, py + cos(ang) * 8f * d,
                    2.5f * d, if (i % 3 == 0) white else teal, ((190 * (1f - f)) * fade).toInt().coerceIn(0, 190))
            }
        }

        // the list spins, tilts and is sucked up the funnel
        val scale = 1f - lift * 0.82f
        val alpha = (255 * (1f - CutDraw.seg(t, 0.68f, 0.94f))).toInt().coerceIn(0, 255)
        val cxNow = snap.cx + sin(t * 16f) * 22f * d * lift
        val cyNow = CutDraw.lerp(snap.cy, topY, lift)
        canvas.save()
        canvas.translate(cxNow, cyNow)
        canvas.rotate(lift * 720f)
        canvas.scale(scale * (1f - lift * 0.3f * abs(sin(t * 12f))), scale)
        drawCard(canvas, 0f, 0f, alpha = alpha)
        canvas.restore()

        // ground vortex ring and rising leaves
        AnimeFx.magicCircle(canvas, snap.cx, baseY, snap.width * 0.6f * swirl, teal, (200 * (1f - lift) * fade).toInt().coerceIn(0, 200),
            rot = t * 260f, squashY = 0.26f)
        for (i in 0 until 18) {
            val f = ((t * 1.7f + i * 0.11f) % 1f)
            val ang = grad(i * 61f + t * 420f)
            val rw = snap.width * (0.55f - f * 0.4f)
            val px = snap.cx + cos(ang) * rw
            val py = baseY - f * snap.height * 1.8f
            AnimeFx.petal(canvas, px, py, 7f * d, t * 420f + i * 50f, if (i % 2 == 0) teal else white,
                (220 * (1f - f) * fade).toInt().coerceIn(0, 220))
        }
        if (t < 0.2f) AnimeFx.flash(canvas, 0xFFCCFBF1.toInt(), (120 * (1f - t / 0.2f)).toInt())
    }
}

/** 4. A colossal energy dragon coils around the list and sweeps a roaring beam across it. */
internal class DragonBreath(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1350, a, s, act, fin, actionAt = 0.5f) {

    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val jade = 0xFF10B981.toInt()
        val lime = 0xFFA3E635.toInt()
        val white = 0xFFFFFFFF.toInt()
        val coil = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.32f))
        val charge = CutDraw.easeIn(CutDraw.seg(t, 0.28f, 0.46f))
        val sweep = CutDraw.easeInOut(CutDraw.seg(t, 0.46f, 0.78f))
        val fade = 1f - CutDraw.seg(t, 0.76f, 1f)

        // dragon body coiling in a big serpentine behind the list
        if (coil > 0f && t < 0.8f) {
            val a = (255 * coil * (1f - CutDraw.seg(t, 0.7f, 0.8f))).toInt().coerceIn(0, 255)
            val path = Path()
            val pts = 28
            for (i in 0 until pts) {
                val f = i / (pts - 1f)
                val xx = snap.cx - snap.width * 0.75f + f * snap.width * 1.5f
                val yy = snap.cy + sin(f * PI.toFloat() * 2.4f + 0.6f) * snap.height * 0.55f - snap.height * 0.15f
                if (i == 0) path.moveTo(xx, yy) else path.lineTo(xx, yy)
            }
            canvas.drawPath(path, CutDraw.stroke(0xFF064E3B.toInt(), 34f * d, android.graphics.Paint.Cap.ROUND).also { it.alpha = a })
            canvas.drawPath(path, CutDraw.stroke(jade, 24f * d, android.graphics.Paint.Cap.ROUND).also { it.alpha = a })
            canvas.drawPath(path, CutDraw.stroke(lime, 8f * d, android.graphics.Paint.Cap.ROUND).also { it.alpha = (a * 0.8f).toInt() })
            // dorsal fins along the body
            for (i in 2 until pts - 2 step 2) {
                val f = i / (pts - 1f)
                val xx = snap.cx - snap.width * 0.75f + f * snap.width * 1.5f
                val yy = snap.cy + sin(f * PI.toFloat() * 2.4f + 0.6f) * snap.height * 0.55f - snap.height * 0.15f
                val fin = Path()
                fin.moveTo(xx - 14f * d, yy - 14f * d)
                fin.lineTo(xx, yy - 44f * d)
                fin.lineTo(xx + 14f * d, yy - 14f * d)
                fin.close()
                canvas.drawPath(fin, CutDraw.fill(lime, (a * 0.75f).toInt().coerceIn(0, 255)))
            }
            // dragon head at the right end, jaws opening toward the list
            val hx = snap.cx + snap.width * 0.72f
            val hy = snap.cy + sin(PI.toFloat() * 2.4f + 0.6f) * snap.height * 0.55f - snap.height * 0.15f
            val jaw = 18f * d * (0.5f + charge) + sin(t * 30f) * 3f * d
            AnimeFx.glow(canvas, hx, hy, 60f * d, jade, (170 * a / 255))
            val snout = Path()
            snout.moveTo(hx + 70f * d, hy - 8f * d)
            snout.lineTo(hx - 20f * d, hy - 34f * d)
            snout.lineTo(hx - 40f * d, hy - jaw)
            snout.lineTo(hx - 40f * d, hy + jaw)
            snout.lineTo(hx - 20f * d, hy + 34f * d)
            snout.close()
            canvas.drawPath(snout, CutDraw.fill(0xFF065F46.toInt(), a))
            canvas.drawPath(snout, CutDraw.stroke(lime, 3f * d).also { it.alpha = a })
            // glowing eye
            AnimeFx.glow(canvas, hx - 4f * d, hy - 10f * d, 18f * d, 0xFFFDE047.toInt(), a)
            canvas.drawCircle(hx - 4f * d, hy - 10f * d, 4f * d, CutDraw.fill(white, a))
            // teeth
            for (i in 0 until 5) {
                val ty = hy - jaw + i * (jaw * 0.5f)
                if (ty > hy) break
                val tooth = Path()
                tooth.moveTo(hx - 34f * d, ty)
                tooth.lineTo(hx - 52f * d, ty + 5f * d)
                tooth.lineTo(hx - 34f * d, ty + 10f * d)
                tooth.close()
                canvas.drawPath(tooth, CutDraw.fill(white, a))
            }
        }

        // the list is blasted toward the left and dissolves in the beam
        if (t < 0.42f) {
            drawCard(canvas, snap.cx, snap.cy + sin(t * 40f) * 1.5f * d, alpha = 255)
        } else {
            val alpha = (255 * (1f - CutDraw.seg(t, 0.62f, 0.86f))).toInt().coerceIn(0, 255)
            canvas.save()
            canvas.translate(snap.cx - sweep * snap.width * 0.65f, snap.cy + sweep * 12f * d)
            canvas.rotate(-sweep * 18f)
            canvas.scale(1f - sweep * 0.45f, 1f - sweep * 0.2f)
            drawCard(canvas, 0f, 0f, alpha = alpha)
            canvas.restore()
        }

        // roaring beam sweeping from the dragon's mouth across the whole list
        if (t >= 0.42f && t < 0.84f) {
            val startX = snap.cx + snap.width * 0.62f
            val startY = snap.cy - snap.height * 0.05f
            val endX = CutDraw.lerp(startX, snap.cx - snap.width * 0.85f, sweep)
            val bw = (26f + 34f * sin(sweep * PI).toFloat()) * d
            AnimeFx.beam(canvas, startX, startY, endX, snap.cy + sin(t * 24f) * 18f * d, bw, white, jade, (250 * (1f - CutDraw.seg(t, 0.7f, 0.84f))).toInt())
            // beam blast flare at the moving head
            AnimeFx.glow(canvas, endX, snap.cy, 110f * d, lime, 220)
            AnimeFx.explosionShards(canvas, endX, snap.cy, 16, 110f * d, lime, 0.9f)
            AnimeFx.ring(canvas, endX, snap.cy, bw * 3.2f, white, 4f * d, 200, 1f)
            for (i in 0 until 10) {
                val f = ((t * 2.6f + i * 0.19f) % 1f)
                val yy = snap.cy + (i - 4.5f) * snap.height * 0.14f
                AnimeFx.flame(canvas, endX + f * 70f * d, yy, 14f * d, 46f * d * (1f - f * 0.5f),
                    if (i % 2 == 0) jade else lime, (200 * (1f - f)).toInt(), seed = i * 1.3f + t * 8f)
            }
            if (t < 0.54f) AnimeFx.flash(canvas, 0xFFD1FAE5.toInt(), (190 * (1f - CutDraw.seg(t, 0.46f, 0.54f))).toInt())
        }
        AnimeFx.embers(canvas, snap.cx, snap.cy, 20, snap.width * 0.9f, CutDraw.seg(t, 0.45f, 1f), lime,
            (210 * (1f - fade)).toInt(), seed = 7f)
    }
}

/** 5. A legion of shadow hands erupts from the ground and drags the entire list under. */
internal class ShadowLegion(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1350, a, s, act, fin, actionAt = 0.46f) {

    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val dark = 0xFF090312.toInt()
        val violet = 0xFF6D28D9.toInt()
        val magenta = 0xFFE879F9.toInt()
        val wake = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.34f))
        val grab = CutDraw.easeOut(CutDraw.seg(t, 0.3f, 0.5f))
        val sink = CutDraw.easeIn(CutDraw.seg(t, 0.46f, 0.94f))
        val fade = 1f - CutDraw.seg(t, 0.86f, 1f)
        val groundY = snap.cy + snap.height * 0.44f

        // cursed ground spreading in from the bottom
        if (wake > 0f) {
            val gy = CutDraw.lerp(snap.cy + snap.height * 0.65f, groundY, wake)
            canvas.drawRect(snap.cx - snap.width * 0.62f, gy, snap.cx + snap.width * 0.62f, gy + 200f * d,
                CutDraw.fill(dark, (235 * wake * fade).toInt().coerceIn(0, 235)))
            // glowing cracks in the ground
            for (i in 0 until 7) {
                val x1 = snap.cx + (i - 3) * snap.width * 0.16f
                CutDraw.lightning(canvas, x1, gy, x1 + (i - 3) * 18f * d, gy + 60f * d, i * 3.1f + t * 12f, 3f * d, magenta,
                    (210 * wake * fade).toInt())
            }
            AnimeFx.glowOval(canvas, snap.cx, gy, snap.width * 0.65f, 50f * d, violet, (150 * wake * fade).toInt())
            AnimeFx.spiral(canvas, snap.cx, gy, snap.width * 0.55f * wake, violet, (170 * wake * fade).toInt(), rot = t * 140f, arms = 5)
        }

        // the list sinks into the shadow pool, tilting and darkening
        if (t < 0.34f) {
            drawCard(canvas, snap.cx, snap.cy, alpha = 255)
        } else {
            val a = (255 * (1f - CutDraw.seg(t, 0.62f, 0.96f))).toInt().coerceIn(0, 255)
            val sc = 1f - sink * 0.35f
            canvas.save()
            canvas.translate(snap.cx, snap.cy + sink * snap.height * 0.72f)
            canvas.rotate(sink * 6f * sin(t * 22f))
            canvas.scale(sc, sc)
            drawCard(canvas, 0f, 0f, alpha = a)
            // darkening tint over the sinking list
            canvas.drawRect(-snap.width / 2f, -snap.height / 2f, snap.width / 2f, snap.height / 2f,
                CutDraw.fill(dark, (190 * sink).toInt().coerceIn(0, 190)))
            canvas.restore()
        }

        // shadow hands bursting from the ground and clenching the list
        val handCount = 9
        for (i in 0 until handCount) {
            val start = 0.12f + (i % 3) * 0.05f
            val rise = CutDraw.easeOut(CutDraw.seg(t, start, start + 0.3f))
            if (rise <= 0f) continue
            val hx = snap.cx + ((i / 2) - 2) * snap.width * 0.2f + (i % 2) * snap.width * 0.05f
            val reach = snap.height * (0.62f - sink * 0.2f) * rise
            val hy = groundY + 30f * d - reach
            val wristW = 20f * d
            val palmW = 34f * d
            val handA = (235 * rise * fade).toInt().coerceIn(0, 235)
            // arm/wrist rising from the ground
            canvas.drawRoundRect(RectF(hx - wristW, hy, hx + wristW, groundY + 40f * d), wristW, wristW,
                CutDraw.fill(dark, handA))
            canvas.drawRoundRect(RectF(hx - wristW + 5f * d, hy + 10f * d, hx + wristW - 5f * d, groundY + 40f * d), wristW * 0.5f, wristW * 0.5f,
                CutDraw.fill(violet, (handA * 0.35f).toInt().coerceIn(0, 255)))
            // palm
            canvas.drawOval(RectF(hx - palmW, hy - palmW * 0.8f, hx + palmW, hy + palmW * 0.8f), CutDraw.fill(dark, handA))
            // fingers curling inward as they grab
            val curl = CutDraw.lerp(-18f, 34f, grab)
            for (f in -2..2) {
                val baseX = hx + f * palmW * 0.42f
                val baseY = hy - palmW * 0.45f
                val ang = grad(-90f + f * 16f + curl * (if (f == 0) 0.6f else 1f))
                val len = palmW * (1.25f - abs(f) * 0.12f)
                val tipX = baseX + cos(ang) * len
                val tipY = baseY + sin(ang) * len
                canvas.drawLine(baseX, baseY, tipX, tipY, CutDraw.stroke(dark, 15f * d, android.graphics.Paint.Cap.ROUND).also { it.alpha = handA })
                canvas.drawLine(baseX, baseY, tipX, tipY, CutDraw.stroke(violet, 4f * d, android.graphics.Paint.Cap.ROUND).also { it.alpha = (handA * 0.6f).toInt().coerceIn(0, 255) })
                // sharp claw tip
                canvas.drawCircle(tipX, tipY, 5f * d, CutDraw.fill(magenta, handA))
            }
            // glowing palm sigil
            canvas.drawCircle(hx, hy, 8f * d * (0.6f + 0.4f * sin(t * 20f + i)), CutDraw.fill(magenta, (handA * 0.85f).toInt().coerceIn(0, 255)))
            AnimeFx.glow(canvas, hx, hy, 46f * d, violet, (120 * rise * fade).toInt())
        }

        // dark splash closing over the last card fragments
        if (sink > 0.4f) {
            val close = CutDraw.easeOut(CutDraw.seg(t, 0.72f, 0.96f))
            canvas.drawOval(RectF(snap.cx - snap.width * 0.58f, groundY - 40f * d * close, snap.cx + snap.width * 0.58f, groundY + 50f * d),
                CutDraw.fill(dark, (245 * close).toInt().coerceIn(0, 245)))
        }
        AnimeFx.embers(canvas, snap.cx, groundY, 22, snap.width * 0.8f, CutDraw.seg(t, 0.3f, 1f), magenta,
            (200 * fade).toInt(), seed = 13f)
        if (t in 0.28f..0.46f) AnimeFx.flash(canvas, 0xFF2E1065.toInt(), (160 * sin(CutDraw.seg(t, 0.28f, 0.46f) * PI).toFloat()).toInt().coerceAtLeast(0))
    }
}

/** 6. A massive celestial seal circle opens beneath the list and a pillar of light erases it. */
internal class CelestialSeal(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1350, a, s, act, fin, actionAt = 0.5f) {

    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val gold = 0xFFFBBF24.toInt()
        val cream = 0xFFFEF9C3.toInt()
        val white = 0xFFFFFFFF.toInt()
        val open = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.36f))
        val rise = CutDraw.seg(t, 0.32f, 0.52f)
        val erase = CutDraw.easeIn(CutDraw.seg(t, 0.48f, 0.9f))
        val fade = 1f - CutDraw.seg(t, 0.82f, 1f)
        val baseY = snap.cy + snap.height * 0.5f

        // giant layered seal circles under the list
        if (open > 0f && t < 0.86f) {
            val a = (235 * fade * (1f - CutDraw.seg(t, 0.78f, 0.86f))).toInt().coerceIn(0, 235)
            AnimeFx.glowOval(canvas, snap.cx, baseY, snap.width * 0.8f * open, 90f * d, gold, (150 * a / 235))
            AnimeFx.magicCircle(canvas, snap.cx, baseY, snap.width * 0.68f * open, gold, a, rot = t * 80f, squashY = 0.3f)
            AnimeFx.magicCircle(canvas, snap.cx, baseY, snap.width * 0.5f * open, cream, (a * 0.9f).toInt().coerceIn(0, 255), rot = -t * 120f, squashY = 0.3f)
            AnimeFx.ring(canvas, snap.cx, baseY, snap.width * 0.74f * open, white, 3f * d, a, 0.3f)
            AnimeFx.ring(canvas, snap.cx, baseY, snap.width * 0.78f * open + sin(t * 26f) * 6f * d, gold, 2.5f * d, (a * 0.7f).toInt().coerceIn(0, 255), 0.3f)
        }

        // vertical light pillar rising from the seal, wider and brighter than the list
        if (rise > 0f && t < 0.9f) {
            val pw = snap.width * 0.56f * CutDraw.easeOut(rise)
            val pa = (190 * (1f - CutDraw.seg(t, 0.66f, 0.9f))).toInt().coerceIn(0, 190)
            canvas.drawRect(snap.cx - pw, 0f, snap.cx + pw, baseY, CutDraw.fill(gold, (pa * 0.35f).toInt()))
            canvas.drawRect(snap.cx - pw * 0.72f, 0f, snap.cx + pw * 0.72f, baseY, CutDraw.fill(cream, (pa * 0.65f).toInt()))
            canvas.drawRect(snap.cx - pw * 0.38f, 0f, snap.cx + pw * 0.38f, baseY, CutDraw.fill(white, pa))
            // ascending rune glyphs in the pillar
            for (i in 0 until 10) {
                val f = ((t * 1.8f + i * 0.1f) % 1f)
                val yy = baseY - f * snap.height * 1.5f
                val xx = snap.cx + ((i % 5) - 2) * pw * 0.3f
                canvas.drawRect(xx - 3f * d, yy - 10f * d, xx + 3f * d, yy + 10f * d,
                    CutDraw.fill(gold, (200 * (1f - f) * pa / 190).toInt().coerceIn(0, 200)))
            }
            // horizontal scan rings climbing the pillar
            for (i in 0 until 4) {
                val f = ((t * 1.3f + i * 0.25f) % 1f)
                val yy = baseY - f * snap.height * 1.2f
                AnimeFx.ring(canvas, snap.cx, yy, pw * 1.05f, cream, 3f * d, (170 * (1f - f) * pa / 190).toInt().coerceIn(0, 170), 0.2f)
            }
        }

        // the list is lifted slightly and erased from bottom to top
        val alpha = (255 * (1f - CutDraw.seg(t, 0.5f, 0.86f))).toInt().coerceIn(0, 255)
        val lift = CutDraw.easeOut(CutDraw.seg(t, 0.3f, 0.5f))
        if (t < 0.56f) {
            canvas.save()
            canvas.translate(snap.cx, snap.cy - lift * 18f * d)
            canvas.scale(1f + lift * 0.03f, 1f + lift * 0.03f)
            drawCard(canvas, 0f, 0f, alpha = 255)
            canvas.restore()
        } else if (erase < 1f) {
            // clip out the part already erased from the top
            val keep = 1f - erase
            canvas.save()
            canvas.translate(snap.cx, snap.cy - lift * 18f * d)
            canvas.clipRect(RectF(-snap.width / 2f, snap.height * (0.5f - keep), snap.width / 2f, snap.height / 2f))
            drawCard(canvas, 0f, 0f, alpha = alpha)
            canvas.restore()
            // burning erase front line
            val fy = snap.cy - lift * 18f * d + snap.height * (0.5f - keep)
            AnimeFx.beam(canvas, snap.cx - snap.width * 0.55f, fy, snap.cx + snap.width * 0.55f, fy, 14f * d, white, gold, 240)
            AnimeFx.glowOval(canvas, snap.cx, fy, snap.width * 0.65f, 36f * d, cream, 200)
            AnimeFx.explosionShards(canvas, snap.cx, fy, 14, snap.width * 0.45f, gold, keep)
        }

        // holy feathers / light motes drifting up
        for (i in 0 until 16) {
            val f = ((t * 1.4f + i * 0.13f) % 1f)
            val px = snap.cx + (i - 7.5f) * snap.width * 0.09f + sin(t * 6f + i) * 12f * d
            val py = baseY - f * snap.height * 1.7f
            CutDraw.sparkle(canvas, px, py, (6f + i % 3 * 3f) * d * (1f - f * 0.5f), if (i % 2 == 0) gold else white,
                (230 * (1f - f) * fade).toInt().coerceIn(0, 230))
        }
        if (t in 0.34f..0.56f) AnimeFx.flash(canvas, 0xFFFFFBEB.toInt(), (200 * sin(CutDraw.seg(t, 0.34f, 0.56f) * PI).toFloat()).toInt().coerceAtLeast(0))
    }
}

/** 7. A storm of gigantic lightning bolts rains down and vaporises the list in a searing whiteout. */
internal class ThunderJudgment(a: Activity, s: Snapshot, act: () -> Unit, fin: () -> Unit) :
    CardSceneEffect(1300, a, s, act, fin, actionAt = 0.5f) {

    override fun draw(canvas: Canvas, t: Float) {
        fireAction(t)
        val blue = 0xFF3B82F6.toInt()
        val yellow = 0xFFFDE047.toInt()
        val white = 0xFFFFFFFF.toInt()
        val build = CutDraw.seg(t, 0f, 0.34f)
        val strike = CutDraw.easeIn(CutDraw.seg(t, 0.3f, 0.5f))
        val blast = CutDraw.seg(t, 0.48f, 0.72f)
        val fade = 1f - CutDraw.seg(t, 0.74f, 1f)

        // storm clouds gathering above the list
        if (build > 0f && t < 0.8f) {
            val a = (220 * build * (1f - CutDraw.seg(t, 0.68f, 0.8f))).toInt().coerceIn(0, 220)
            for (i in 0 until 9) {
                val cx = snap.cx + (i - 4) * snap.width * 0.17f
                val cy = snap.cy - snap.height * (0.72f + 0.06f * sin(i * 2.1f + t * 4f))
                CutDraw.cloud(canvas, cx, cy, snap.width * 0.24f, 0xFF1E293B.toInt(), a)
            }
            // flickering charge glow inside the clouds
            for (i in 0 until 5) {
                val px = snap.cx + (i - 2) * snap.width * 0.22f
                val py = snap.cy - snap.height * 0.68f
                AnimeFx.glow(canvas, px, py, 60f * d * (0.6f + 0.4f * sin(t * 30f + i * 2f)), blue, (180 * build * fade).toInt().coerceIn(0, 180))
            }
        }

        // main judgment bolt obliterating the list
        if (strike > 0f) {
            val topY = snap.cy - snap.height * 1.4f
            val midX = snap.cx + sin(t * 60f) * 16f * d
            val boltA = (250 * (1f - CutDraw.seg(t, 0.68f, 0.92f))).toInt().coerceIn(0, 250)
            for (i in 0 until 3) {
                val offX = (i - 1) * snap.width * 0.12f
                CutDraw.lightning(canvas, midX + offX * 0.4f, topY, snap.cx + offX, snap.cy + snap.height * 0.4f * strike,
                    i * 2.7f + t * 40f, (16f - i * 4f) * d, blue, (boltA * 0.7f).toInt().coerceIn(0, 255))
                CutDraw.lightning(canvas, midX + offX * 0.4f, topY, snap.cx + offX, snap.cy + snap.height * 0.4f * strike,
                    i * 2.7f + t * 40f + 0.4f, (9f - i * 2f) * d, yellow, boltA)
                CutDraw.lightning(canvas, midX + offX * 0.4f, topY, snap.cx + offX, snap.cy + snap.height * 0.4f * strike,
                    i * 2.7f + t * 40f + 0.9f, 3.5f * d, white, boltA)
            }
            // branching forks
            for (i in 0 until 7) {
                val fy = CutDraw.lerp(topY, snap.cy, 0.25f + i * 0.1f)
                val fx = midX + sin(i * 2.3f) * snap.width * 0.12f
                val bx = fx + (if (i % 2 == 0) -1f else 1f) * snap.width * (0.22f + (i % 3) * 0.08f)
                val by = fy + snap.height * 0.32f * strike
                CutDraw.lightning(canvas, fx, fy, bx, by, i * 1.7f + t * 30f, 5f * d, blue, (boltA * 0.8f).toInt().coerceIn(0, 255))
                CutDraw.lightning(canvas, fx, fy, bx, by, i * 1.7f + t * 30f + 0.5f, 2.5f * d, white, (boltA * 0.9f).toInt().coerceIn(0, 255))
            }
        }

        // the list flashes to silhouette then disintegrates into shards
        if (blast <= 0f) {
            drawCard(canvas, snap.cx, snap.cy, alpha = 255)
            if (strike > 0f) {
                canvas.drawRect(snap.cx - snap.width / 2f, snap.cy - snap.height / 2f, snap.cx + snap.width / 2f, snap.cy + snap.height / 2f,
                    CutDraw.fill(white, (230 * strike).toInt().coerceIn(0, 230)))
            }
        } else {
            val g = CutDraw.easeOut(blast)
            for (i in 0 until 12) {
                val col = i % 4
                val row = i / 4
                val cw = snap.width / 4f
                val ch = snap.height / 3f
                val piece = Path().apply {
                    addRect(RectF(-snap.width / 2f + col * cw, -snap.height / 2f + row * ch,
                        -snap.width / 2f + (col + 1) * cw, -snap.height / 2f + (row + 1) * ch), Path.Direction.CW)
                }
                val dx = (col - 1.5f) * g * snap.width * 0.34f
                val dy = (row - 1f) * g * snap.height * 0.4f - g * 20f * d
                val alpha = (255 * (1f - CutDraw.seg(blast, 0.35f, 1f))).toInt().coerceIn(0, 255)
                canvas.save()
                canvas.translate(snap.cx + dx, snap.cy + dy)
                canvas.rotate(g * (i % 2 * 2 - 1) * 32f)
                drawCardPiece(canvas, piece, 0f, 0f, alpha = alpha)
                canvas.restore()
            }
        }

        // ground impact ring and residual arcs
        if (blast > 0f && blast < 1f) {
            val r = snap.width * (0.2f + CutDraw.easeOut(blast) * 0.9f)
            val gy = snap.cy + snap.height * 0.42f
            AnimeFx.ring(canvas, snap.cx, gy, r, yellow, (7f * (1f - blast) + 2f) * d, (230 * (1f - blast)).toInt(), 0.28f)
            AnimeFx.ring(canvas, snap.cx, snap.cy, r * 0.8f, blue, 4f * d * (1f - blast), (200 * (1f - blast)).toInt())
            AnimeFx.explosionShards(canvas, snap.cx, snap.cy, 22, r, yellow, 1f - blast)
            AnimeFx.glow(canvas, snap.cx, snap.cy, r * 1.2f, blue, (180 * (1f - blast)).toInt())
        }
        // residual crackle around the edges
        for (i in 0 until 6) {
            val ang = grad(i * 60f + t * 90f)
            val r0 = snap.width * 0.45f
            val r1 = snap.width * (0.62f + 0.1f * sin(t * 18f + i))
            val x1 = snap.cx + cos(ang) * r0
            val y1 = snap.cy + sin(ang) * r0 * 0.7f
            CutDraw.lightning(canvas, x1, y1, snap.cx + cos(ang) * r1, snap.cy + sin(ang) * r1 * 0.7f,
                i * 2.1f + t * 26f, 2.5f * d, blue, (200 * (1f - fade) * (0.5f + 0.5f * sin(t * 24f + i))).toInt().coerceIn(0, 200))
        }
        val fl = when {
            t in 0.44f..0.6f -> 1f - CutDraw.seg(t, 0.44f, 0.6f)
            t < 0.12f -> 1f - t / 0.12f
            else -> 0f
        }
        if (fl > 0f) AnimeFx.flash(canvas, white, (235 * fl).toInt().coerceIn(0, 235))
    }
}
