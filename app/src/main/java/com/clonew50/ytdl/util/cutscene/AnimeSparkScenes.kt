package com.clonew50.ytdl.util.cutscene

import android.app.Activity
import android.graphics.Canvas
import android.graphics.Path
import android.graphics.RectF
import com.clonew50.ytdl.util.cutscene.CutSceneFx.Snapshot
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Anime-styled short scenes: power-up bursts, time-stop, awakens and shadow
 * clones. They never hide the card underneath and never run item actions.
 */
object AnimeSparkScenes {
    const val celebrateCount = 10
    const val pauseCount = 5
    const val resumeCount = 5
    const val copyCount = 5

    fun celebrate(index: Int, activity: Activity, snap: Snapshot?): CutSceneEffect = when (index) {
        0 -> PowerUpAura(activity, snap)
        1 -> CherryBlossomStorm(activity, snap)
        2 -> HakiBurst(activity, snap)
        3 -> ChakraFlare(activity, snap)
        4 -> SummoningCircle(activity, snap)
        5 -> SpiritFireworks(activity, snap)
        6 -> SpeedStar(activity, snap)
        7 -> ThunderGod(activity, snap)
        8 -> EmberCrown(activity, snap)
        else -> SpiritBolt(activity, snap)
    }

    fun pause(index: Int, activity: Activity, snap: Snapshot): CutSceneEffect = when (index) {
        0 -> TimeStop(activity, snap)
        1 -> IceLock(activity, snap)
        2 -> GravitySeal(activity, snap)
        3 -> ChainBind(activity, snap)
        else -> StasisRipple(activity, snap)
    }

    fun resume(index: Int, activity: Activity, snap: Snapshot): CutSceneEffect = when (index) {
        0 -> FlameBoost(activity, snap)
        1 -> WindRelease(activity, snap)
        2 -> LightningDash(activity, snap)
        3 -> AnimeThawBurst(activity, snap)
        else -> AwakenAura(activity, snap)
    }

    fun copy(index: Int, activity: Activity, snap: Snapshot): CutSceneEffect = when (index) {
        0 -> CloneJutsu(activity, snap)
        1 -> ScrollSeal(activity, snap)
        2 -> MirrorSplit(activity, snap)
        3 -> DataRune(activity, snap)
        else -> ShadowCopy(activity, snap)
    }
}

private fun arad(deg: Float): Float = (deg * PI / 180.0).toFloat()

private open class AnimeSnapEffect(
    durationMs: Long,
    protected val activity: Activity,
    protected val snap: Snapshot?
) : CutSceneEffect(durationMs, cinematic = false) {
    protected val d: Float = activity.resources.displayMetrics.density
    override fun onDone() {
        snap?.recycle()
    }

    protected val cx: Float get() = if (snap != null && snap.bitmap != null) snap.cx else 360f * d
    protected val cy: Float get() = if (snap != null && snap.bitmap != null) snap.cy else 420f * d
    protected val sw: Float get() = if (snap != null && snap.bitmap != null) snap.width else 520f * d
    protected val sh: Float get() = if (snap != null && snap.bitmap != null) snap.height else 200f * d

    protected fun drawSnap(canvas: Canvas, cx: Float, cy: Float, rot: Float = 0f, scale: Float = 1f, alpha: Int = 255): Boolean {
        val s = snap
        val bmp = s?.bitmap
        if (s == null || bmp == null) return false
        val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG)
        p.alpha = alpha.coerceIn(0, 255)
        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(rot)
        canvas.scale(scale, scale)
        canvas.drawBitmap(bmp, null, RectF(-s.width / 2f, -s.height / 2f, s.width / 2f, s.height / 2f), p)
        canvas.restore()
        return true
    }
}

/** Celebrate 0: blue-white power-up aura bursts upward around the card with rising gravel. */
private class PowerUpAura(a: Activity, s: Snapshot?) : AnimeSnapEffect(1000, a, s) {
    override fun draw(canvas: Canvas, t: Float) {
        val blue = 0xFF38BDF8.toInt()
        val white = 0xFFFFFFFF.toInt()
        val rise = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.45f))
        val fade = 1f - CutDraw.seg(t, 0.6f, 1f)
        val a = (255 * fade).toInt().coerceIn(0, 255)
        AnimeFx.glowOval(canvas, cx, cy, sw * (0.6f + rise * 0.5f), sh * (0.7f + rise * 0.5f), blue, (150 * fade).toInt())
        // ground crack under the card
        val crack = CutDraw.seg(t, 0f, 0.3f)
        for (i in 0 until 6) {
            val ang = arad(20f + i * 28f)
            val len = sw * 0.75f * crack
            CutDraw.lightning(canvas, cx, cy + sh * 0.42f, cx + cos(ang) * len, cy + sh * 0.42f + sin(ang) * len * 0.35f, i * 3f, 3f * d, blue, (220 * fade).toInt())
        }
        AnimeFx.aura(canvas, cx, cy, sw * 0.62f, sh * 0.72f, blue, (210 * fade).toInt(), t, count = 12)
        AnimeFx.aura(canvas, cx, cy, sw * 0.45f, sh * 0.55f, white, (150 * fade).toInt(), t + 0.5f, count = 8)
        // rising stone chunks
        for (i in 0 until 10) {
            val f = (t * 1.6f + i * 0.11f) % 1f
            val px = cx + (i - 4.5f) * sw * 0.11f + sin(i * 2f + t * 6f) * 10f * d
            val py = cy + sh * 0.45f - f * sh * 1.5f
            canvas.drawRoundRect(RectF(px - 5f * d, py - 4f * d, px + 5f * d, py + 4f * d), 2f * d, 2f * d,
                CutDraw.fill(0xFF94A3B8.toInt(), (190 * fade * (1f - f)).toInt().coerceIn(0, 190)))
        }
        AnimeFx.ring(canvas, cx, cy + sh * 0.4f, sw * (0.2f + rise * 0.75f), white, 4f * d * (1f - rise) + 1f, (220 * fade).toInt(), 0.3f)
        val pop = 1f - CutDraw.seg(t, 0.12f, 0.36f)
        if (t > 0.1f && pop > 0f) AnimeFx.flash(canvas, white, (120 * pop * pop).toInt())
        AnimeFx.sparks(canvas, cx, cy, 18, sw * 0.85f * rise, blue, (200 * fade).toInt(), seed = 2f)
    }
}

/** Celebrate 1: a storm of pink petals spirals around the card and bursts outward. */
private class CherryBlossomStorm(a: Activity, s: Snapshot?) : AnimeSnapEffect(1050, a, s) {
    override fun draw(canvas: Canvas, t: Float) {
        val pink = 0xFFFF8FB3.toInt()
        val pale = 0xFFFFD6E4.toInt()
        val spin = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.55f))
        val fade = 1f - CutDraw.seg(t, 0.65f, 1f)
        val a = (255 * fade).toInt().coerceIn(0, 255)
        AnimeFx.glow(canvas, cx, cy, sw * (0.5f + spin * 0.5f), pink, (110 * fade).toInt())
        AnimeFx.spiral(canvas, cx, cy, sw * (0.35f + spin * 0.45f), pink, (160 * fade).toInt(), rot = t * 200f, arms = 4)
        for (i in 0 until 26) {
            val ang = arad(i * 13.8f + t * 260f)
            val dist = sw * (0.2f + spin * 0.8f) * (0.5f + 0.5f * abs(sin(i * 1.7f)))
            val px = cx + cos(ang) * dist * 1.15f
            val py = cy + sin(ang) * dist * 0.55f - CutDraw.seg(t, 0.3f, 1f) * sh * 0.4f * (i % 3) / 2f
            AnimeFx.petal(canvas, px, py, (7f + i % 4 * 2f) * d, t * 320f + i * 40f, if (i % 2 == 0) pink else pale, (230 * fade).toInt())
        }
        // two blossom rings
        AnimeFx.ring(canvas, cx, cy, sw * (0.25f + spin * 0.65f), pale, 3f * d, (190 * fade).toInt(), 0.6f)
        AnimeFx.ring(canvas, cx, cy, sw * (0.15f + spin * 0.45f), pink, 2.5f * d, (170 * fade).toInt(), 0.6f)
        val fl = 1f - CutDraw.seg(t, 0.05f, 0.3f)
        if (t < 0.3f) AnimeFx.flash(canvas, 0xFFFFF0F5.toInt(), (90 * fl).toInt())
    }
}

/** Celebrate 2: dark crimson Haki erupts in jagged black bolts and a heavy shockwave. */
private class HakiBurst(a: Activity, s: Snapshot?) : AnimeSnapEffect(900, a, s) {
    override fun draw(canvas: Canvas, t: Float) {
        val red = 0xFFB91C1C.toInt()
        val dark = 0xFF1C0A0A.toInt()
        val burst = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.4f))
        val fade = 1f - CutDraw.seg(t, 0.55f, 1f)
        AnimeFx.glow(canvas, cx, cy, sw * (0.4f + burst * 0.9f), dark, (200 * fade).toInt())
        // black-red jagged bolts radiating outwards
        for (i in 0 until 10) {
            val ang = arad(i * 36f + 8f)
            val len = sw * (0.35f + burst * 0.7f) * (0.75f + 0.25f * abs(cos(i * 2.1f)))
            val bx = cx + cos(ang) * len
            val by = cy + sin(ang) * len * 0.6f
            CutDraw.lightning(canvas, cx, cy, bx, by, i * 1.3f + t * 20f, 5f * d, dark, (240 * fade).toInt())
            CutDraw.lightning(canvas, cx, cy, bx, by, i * 1.3f + t * 20f + 0.5f, 2.5f * d, red, (240 * fade).toInt())
        }
        // heavy expanding shock rings
        for (i in 0 until 3) {
            AnimeFx.ring(canvas, cx, cy, sw * (0.2f + burst * (0.7f + i * 0.22f)), if (i == 0) red else dark, (6f - i) * d * (1f - burst * 0.8f), (220 * fade).toInt(), 0.62f)
        }
        AnimeFx.sparks(canvas, cx, cy, 22, sw * 1.0f * burst, red, (230 * fade).toInt(), seed = 9f)
        val pop = 1f - CutDraw.seg(t, 0f, 0.22f)
        if (t < 0.22f) AnimeFx.flash(canvas, dark, (170 * pop).toInt())
    }
}

/** Celebrate 3: blue chakra spins into a vortex behind the card with focus lines. */
private class ChakraFlare(a: Activity, s: Snapshot?) : AnimeSnapEffect(900, a, s) {
    override fun draw(canvas: Canvas, t: Float) {
        val cyan = 0xFF22D3EE.toInt()
        val blue = 0xFF2563EB.toInt()
        val open = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.4f))
        val fade = 1f - CutDraw.seg(t, 0.58f, 1f)
        AnimeFx.glow(canvas, cx, cy, sw * (0.45f + open * 0.5f), cyan, (150 * fade).toInt())
        AnimeFx.spiral(canvas, cx, cy, sw * 0.55f * open, cyan, (200 * fade).toInt(), rot = t * 360f, arms = 3)
        AnimeFx.spiral(canvas, cx, cy, sw * 0.4f * open, blue, (180 * fade).toInt(), rot = -t * 300f + 60f, arms = 3)
        AnimeFx.speedLines(canvas, cx, cy, sw * 0.55f, sw * 0.55f + sw * 0.55f * open, 24, cyan, (150 * fade).toInt(), phase = t)
        AnimeFx.ring(canvas, cx, cy, sw * 0.58f * open, 0xFFFFFFFF.toInt(), 3f * d, (220 * fade).toInt(), 0.7f)
        AnimeFx.sparks(canvas, cx, cy, 14, sw * 0.8f * open, cyan, (200 * fade).toInt(), seed = 4f)
        if (t < 0.2f) AnimeFx.flash(canvas, 0xFFE0F2FE.toInt(), (110 * (1f - t / 0.2f)).toInt())
    }
}

/** Celebrate 4: a summoning circle draws itself under the card and a light pillar rises. */
private class SummoningCircle(a: Activity, s: Snapshot?) : AnimeSnapEffect(1100, a, s) {
    override fun draw(canvas: Canvas, t: Float) {
        val gold = 0xFFF59E0B.toInt()
        val white = 0xFFFEF3C7.toInt()
        val draw = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.4f))
        val pillar = CutDraw.seg(t, 0.35f, 0.55f)
        val fade = 1f - CutDraw.seg(t, 0.68f, 1f)
        val baseY = cy + sh * 0.55f
        // pillar of light behind card
        if (pillar > 0f) {
            val pw = sw * 0.55f * CutDraw.easeOut(CutDraw.seg(t, 0.35f, 0.55f))
            val pa = (160 * fade * (1f - CutDraw.seg(t, 0.5f, 0.7f))).toInt().coerceIn(0, 160)
            canvas.drawRect(cx - pw, 0f, cx + pw, baseY, CutDraw.fill(gold, (pa * 0.5f).toInt()))
            canvas.drawRect(cx - pw * 0.55f, 0f, cx + pw * 0.55f, baseY, CutDraw.fill(white, pa))
        }
        // summoning circle
        AnimeFx.magicCircle(canvas, cx, baseY, sw * 0.62f * draw, gold, (235 * fade).toInt(), rot = t * 120f, squashY = 0.35f)
        AnimeFx.ring(canvas, cx, baseY, sw * 0.66f * draw, white, 3f * d, (220 * fade).toInt(), 0.35f)
        // rising smoke wisps
        for (i in 0 until 8) {
            val px = cx + (i - 3.5f) * sw * 0.13f
            val py = baseY - CutDraw.seg(t, 0.3f, 1f) * sh * (0.8f + (i % 3) * 0.35f)
            AnimeFx.glow(canvas, px, py, 26f * d, white, (110 * fade).toInt())
        }
        if (pillar > 0f && pillar < 1f) AnimeFx.flash(canvas, white, (130 * sin(pillar * PI).toFloat()).toInt().coerceAtLeast(0))
    }
}

/** Celebrate 5: three waves of spirit fireworks bloom in different colours. */
private class SpiritFireworks(a: Activity, s: Snapshot?) : AnimeSnapEffect(1150, a, s) {
    override fun draw(canvas: Canvas, t: Float) {
        val cols = intArrayOf(0xFFFF6B9A.toInt(), 0xFF7DD3FC.toInt(), 0xFFFDE047.toInt())
        val fade = 1f - CutDraw.seg(t, 0.75f, 1f)
        AnimeFx.glow(canvas, cx, cy, sw * 0.6f, cols[0], (70 * fade).toInt())
        for (w in 0 until 3) {
            val start = 0.04f + w * 0.22f
            val p = CutDraw.seg(t, start, start + 0.5f)
            if (p <= 0f || p >= 1f) continue
            val ox = cx + (w - 1) * sw * 0.42f
            val oy = cy - sh * 0.15f - (w % 2) * sh * 0.35f
            val r = sw * 0.55f * CutDraw.easeOut(p)
            val col = cols[w]
            val a = (240 * (1f - p)).toInt().coerceIn(0, 240)
            AnimeFx.sparks(canvas, ox, oy, 26, r, col, a, seed = w * 5f)
            AnimeFx.ring(canvas, ox, oy, r, col, 3f * d * (1f - p), a, 0.9f)
            AnimeFx.glow(canvas, ox, oy, r * 0.8f, col, (100 * (1f - p)).toInt())
            // launch trail
            if (p < 0.35f) {
                val ly = oy + (1f - p / 0.35f) * sh * 0.9f
                AnimeFx.slashLine(canvas, ox, ly, ox, oy, 3f * d, col, (230 * (1f - p / 0.35f)).toInt())
            }
        }
        AnimeFx.petal(canvas, cx + sin(t * 8f) * sw * 0.3f, cy - t * sh * 0.6f, 8f * d, t * 240f, cols[2], (200 * fade).toInt())
    }
}

/** Celebrate 6: golden focus lines collapse onto a spinning four-point star glint. */
private class SpeedStar(a: Activity, s: Snapshot?) : AnimeSnapEffect(800, a, s) {
    override fun draw(canvas: Canvas, t: Float) {
        val gold = 0xFFFACC15.toInt()
        val white = 0xFFFFFFFF.toInt()
        val focus = CutDraw.easeIn(CutDraw.seg(t, 0f, 0.35f))
        val pop = CutDraw.easeOutBack(CutDraw.seg(t, 0.3f, 0.55f))
        val fade = 1f - CutDraw.seg(t, 0.6f, 1f)
        AnimeFx.speedLines(canvas, cx, cy, sw * (1.2f - focus * 0.7f), sw * 1.8f, 28, gold, (180 * (1f - foldFade(t))).toInt(), phase = t)
        AnimeFx.glow(canvas, cx, cy, sw * (0.2f + pop * 0.35f), gold, (180 * fade).toInt())
        CutDraw.star(canvas, cx, cy, sw * 0.38f * pop, sw * 0.11f * pop, 4, t * 180f, white, (250 * fade).toInt())
        CutDraw.star(canvas, cx, cy, sw * 0.62f * pop, sw * 0.06f * pop, 4, t * 120f + 45f, gold, (190 * fade).toInt())
        for (i in 0 until 6) {
            val ang = arad(i * 60f + t * 90f)
            CutDraw.sparkle(canvas, cx + cos(ang) * sw * 0.5f * pop, cy + sin(ang) * sh * 0.55f * pop, 9f * d * pop, gold, (220 * fade).toInt())
        }
        AnimeFx.ring(canvas, cx, cy, sw * (0.25f + pop * 0.4f), gold, 3f * d, (200 * fade).toInt(), 0.8f)
    }

    private fun foldFade(t: Float): Float = CutDraw.seg(t, 0.45f, 1f)
}

/** Celebrate 7: jagged lightning bolts rain around the card with a yellow impact flash. */
private class ThunderGod(a: Activity, s: Snapshot?) : AnimeSnapEffect(950, a, s) {
    override fun draw(canvas: Canvas, t: Float) {
        val yellow = 0xFFFDE047.toInt()
        val white = 0xFFFFFFFF.toInt()
        val strike = CutDraw.seg(t, 0f, 0.35f)
        val fade = 1f - CutDraw.seg(t, 0.6f, 1f)
        for (i in 0 until 8) {
            val p = CutDraw.seg(t, i * 0.03f, 0.22f + i * 0.02f)
            if (p <= 0f) continue
            val sx = cx + (i - 3.5f) * sw * 0.16f
            val sy = cy - sh * 1.6f
            val ey = cy + (i % 2 * 2 - 1) * sh * 0.25f * strike
            val ex = sx + (i - 3.5f) * 12f * d
            CutDraw.lightning(canvas, sx, sy, ex, ey, i * 2.7f + t * 30f, (4f - (i % 2)) * d, yellow, (240 * fade).toInt())
            CutDraw.lightning(canvas, sx, sy, ex, ey, i * 2.7f + t * 30f + 0.4f, 2f * d, white, (230 * fade).toInt())
            if (p >= 1f) AnimeFx.sparks(canvas, ex, ey, 8, sw * 0.18f, yellow, (210 * fade).toInt(), seed = i * 3f)
        }
        AnimeFx.glow(canvas, cx, cy, sw * 0.65f, yellow, (130 * fade).toInt())
        AnimeFx.ring(canvas, cx, cy, sw * (0.3f + strike * 0.5f), yellow, 4f * d * (1f - strike * 0.7f), (210 * fade).toInt(), 0.65f)
        val fl = 1f - CutDraw.seg(t, 0.16f, 0.42f)
        if (t > 0.14f && fl > 0f) AnimeFx.flash(canvas, 0xFFFFF9DB.toInt(), (150 * fl * fl).toInt())
    }
}

/** Celebrate 8: a ring of flames ignites around the card and embers spiral up. */
private class EmberCrown(a: Activity, s: Snapshot?) : AnimeSnapEffect(1000, a, s) {
    override fun draw(canvas: Canvas, t: Float) {
        val orange = 0xFFF97316.toInt()
        val gold = 0xFFFDE047.toInt()
        val ignite = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.4f))
        val fade = 1f - CutDraw.seg(t, 0.62f, 1f)
        AnimeFx.glowOval(canvas, cx, cy, sw * (0.55f + ignite * 0.4f), sh * 0.8f, orange, (140 * fade).toInt())
        for (i in 0 until 12) {
            val ang = arad(i * 30f + t * 40f)
            val fx = cx + cos(ang) * sw * 0.55f
            val fy = cy + sin(ang) * sh * 0.55f + sh * 0.2f
            val h = (30f + 24f * ignite + 10f * sin(t * 18f + i)) * d
            AnimeFx.flame(canvas, fx, fy, (13f + i % 3 * 3f) * d, h.coerceAtLeast(6f), if (i % 2 == 0) orange else gold, (210 * fade * ignite).toInt(), seed = i * 1.7f + t * 9f)
        }
        AnimeFx.embers(canvas, cx, cy, 26, sw * 0.9f, CutDraw.seg(t, 0.15f, 1f), orange, (220 * fade).toInt(), seed = 3f)
        AnimeFx.embers(canvas, cx, cy, 14, sw * 0.6f, CutDraw.seg(t, 0.25f, 1f), gold, (220 * fade).toInt(), seed = 15f)
        AnimeFx.ring(canvas, cx, cy, sw * (0.25f + ignite * 0.5f), orange, 4f * d, (190 * fade).toInt(), 0.7f)
    }
}

/** Celebrate 9: a helical spirit bolt rises from the card and detonates overhead. */
private class SpiritBolt(a: Activity, s: Snapshot?) : AnimeSnapEffect(1000, a, s) {
    override fun draw(canvas: Canvas, t: Float) {
        val violet = 0xFFA78BFA.toInt()
        val white = 0xFFFFFFFF.toInt()
        val rise = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.5f))
        val burst = CutDraw.seg(t, 0.48f, 0.72f)
        val fade = 1f - CutDraw.seg(t, 0.7f, 1f)
        val headY = CutDraw.lerp(cy + sh * 0.25f, cy - sh * 1.1f, rise)
        // helical trail
        for (i in 0 until 3) {
            val p = Path()
            for (j in 0..24) {
                val f = j / 24f
                val yy = CutDraw.lerp(cy + sh * 0.35f, headY, f)
                val amp = 26f * d * (1f - f * 0.5f)
                val xx = cx + sin(f * 10f + t * 14f + i * 2.09f) * amp
                if (j == 0) p.moveTo(xx, yy) else p.lineTo(xx, yy)
            }
            canvas.drawPath(p, CutDraw.stroke(if (i == 0) white else violet, 3.5f * d).also { it.alpha = (210 * fade * (0.4f + rise * 0.6f)).toInt().coerceIn(0, 210) })
        }
        AnimeFx.glow(canvas, cx, headY, 42f * d, violet, (210 * fade).toInt())
        canvas.drawCircle(cx, headY, 12f * d, CutDraw.fill(white, (240 * fade).toInt().coerceIn(0, 240)))
        if (burst > 0f) {
            val r = sw * (0.1f + CutDraw.easeOut(burst) * 0.7f)
            AnimeFx.sparks(canvas, cx, headY, 28, r, violet, (240 * (1f - burst)).toInt(), seed = 6f)
            AnimeFx.ring(canvas, cx, headY, r, white, 4f * d * (1f - burst), (230 * (1f - burst)).toInt(), 0.9f)
            AnimeFx.glow(canvas, cx, headY, r * 0.8f, white, (180 * (1f - burst)).toInt())
            if (burst < 0.6f) AnimeFx.flash(canvas, 0xFFF5F3FF.toInt(), (140 * (1f - burst / 0.6f)).toInt())
        }
        AnimeFx.ring(canvas, cx, cy + sh * 0.4f, sw * (0.2f + rise * 0.3f), violet, 3f * d, (170 * fade).toInt(), 0.3f)
    }
}

/** Pause 0: a giant clock face freezes time around the card, dimming the world to sepia. */
private class TimeStop(a: Activity, s: Snapshot) : AnimeSnapEffect(950, a, s) {
    override fun draw(canvas: Canvas, t: Float) {
        val gold = 0xFFFBBF24.toInt()
        val white = 0xFFFFFFFF.toInt()
        val open = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.35f))
        val fade = 1f - CutDraw.seg(t, 0.7f, 1f)
        // sepia overlay deepens then clears
        val tint = (110 * open * fade).toInt().coerceIn(0, 110)
        canvas.drawRect(0f, 0f, canvas.width.toFloat(), canvas.height.toFloat(), CutDraw.fill(0xFF2A1A05.toInt(), tint))
        // clock ring around card
        val r = sw * (0.45f + open * 0.18f)
        AnimeFx.magicCircle(canvas, cx, cy, r, gold, (235 * fade).toInt(), rot = 0f, squashY = 1f)
        for (i in 0 until 12) {
            val ang = arad(i * 30f - 90f)
            val len = if (i % 3 == 0) r * 0.16f else r * 0.09f
            canvas.drawLine(cx + cos(ang) * r * 0.78f, cy + sin(ang) * r * 0.78f, cx + cos(ang) * (r * 0.78f - len), cy + sin(ang) * (r * 0.78f - len),
                CutDraw.stroke(white, 3f * d).also { it.alpha = (230 * fade).toInt().coerceIn(0, 230) })
        }
        // frozen hands trembling in place
        val shake = sin(t * 40f) * 1.6f
        for (i in 0 until 2) {
            val len = if (i == 0) r * 0.48f else r * 0.66f
            val ang = arad(if (i == 0) -45f + shake else 60f + shake)
            canvas.drawLine(cx, cy, cx + cos(ang) * len, cy + sin(ang) * len,
                CutDraw.stroke(if (i == 0) gold else white, (5f - i) * d).also { it.alpha = (240 * fade).toInt().coerceIn(0, 240) })
        }
        canvas.drawCircle(cx, cy, 7f * d, CutDraw.fill(gold, (250 * fade).toInt().coerceIn(0, 250)))
        // radial "stop" ticks bursting outward
        AnimeFx.speedLines(canvas, cx, cy, r * 1.05f, r * 1.45f, 20, gold, (170 * fade * open).toInt(), phase = 0f)
        AnimeFx.ring(canvas, cx, cy, r * (1f + (1f - open) * 0.4f), white, 3f * d, (190 * fade).toInt(), 1f)
    }
}

/** Pause 1: blue ice crystals grow over the card and lock it in a frozen shell. */
private class IceLock(a: Activity, s: Snapshot) : AnimeSnapEffect(1000, a, s) {
    override fun draw(canvas: Canvas, t: Float) {
        val ice = 0xFF7DD3FC.toInt()
        val white = 0xFFE0F2FE.toInt()
        val grow = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.45f))
        val fade = 1f - CutDraw.seg(t, 0.68f, 1f)
        val a = (255 * fade).toInt().coerceIn(0, 255)
        AnimeFx.glowOval(canvas, cx, cy, sw * 0.65f * grow, sh * 0.75f * grow, ice, (120 * fade).toInt())
        // frost overlay creeping over the card
        val cover = (150 * grow * fade).toInt().coerceIn(0, 150)
        canvas.drawRoundRect(RectF(cx - sw / 2f, cy - sh / 2f, cx + sw / 2f, cy + sh / 2f), 14f * d, 14f * d, CutDraw.fill(white, cover))
        // crystal spikes growing from card edges
        for (i in 0 until 14) {
            val ang = arad(i * 360f / 14f + 8f)
            val len = sw * 0.5f * grow * (0.6f + 0.4f * abs(sin(i * 2.3f)))
            val bx = cx + cos(ang) * sw * 0.35f
            val by = cy + sin(ang) * sh * 0.35f
            val tipX = bx + cos(ang) * len
            val tipY = by + sin(ang) * len * 0.7f
            val nx = -sin(ang) * 12f * d
            val ny = cos(ang) * 12f * d
            val p = Path()
            p.moveTo(bx + nx, by + ny)
            p.lineTo(tipX, tipY)
            p.lineTo(bx - nx, by - ny)
            p.close()
            canvas.drawPath(p, CutDraw.fill(white, (200 * fade * grow).toInt().coerceIn(0, 200)))
            canvas.drawPath(p, CutDraw.stroke(ice, 2f * d).also { it.alpha = (230 * fade * grow).toInt().coerceIn(0, 230) })
        }
        // internal cracks
        for (i in 0 until 5) {
            val ang = arad(i * 72f + 20f)
            CutDraw.lightning(canvas, cx, cy, cx + cos(ang) * sw * 0.4f * grow, cy + sin(ang) * sh * 0.4f * grow, i * 2f, 2f * d, ice, (210 * fade * grow).toInt())
        }
        AnimeFx.ring(canvas, cx, cy, sw * (0.4f + grow * 0.2f), white, 4f * d, (220 * fade).toInt(), 0.6f)
        val fl = if (t in 0.4f..0.66f) 1f - CutDraw.seg(t, 0.4f, 0.66f) else 0f
        if (fl > 0f) AnimeFx.flash(canvas, white, (100 * fl).toInt())
    }
}

/** Pause 2: a glowing seal circle drops beneath the card with gravity rings pressing it down. */
private class GravitySeal(a: Activity, s: Snapshot) : AnimeSnapEffect(950, a, s) {
    override fun draw(canvas: Canvas, t: Float) {
        val purple = 0xFFA855F7.toInt()
        val pink = 0xFFF0ABFC.toInt()
        val drop = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.4f))
        val fade = 1f - CutDraw.seg(t, 0.68f, 1f)
        val floorY = cy + sh * 0.55f
        AnimeFx.magicCircle(canvas, cx, floorY, sw * 0.6f * drop, purple, (230 * fade).toInt(), rot = t * 150f, squashY = 0.3f)
        AnimeFx.glowOval(canvas, cx, floorY, sw * 0.7f, 50f * d, purple, (130 * fade).toInt())
        // downward pressing rings
        for (i in 0 until 4) {
            val f = ((t * 1.4f + i * 0.25f) % 1f)
            val yy = CutDraw.lerp(cy - sh * 0.9f, cy + sh * 0.45f, f)
            val sc = 1f - f * 0.45f
            AnimeFx.ring(canvas, cx, yy, sw * 0.5f * sc, pink, 3f * d, (180 * (1f - f) * fade * drop).toInt(), 0.28f)
        }
        // heavy arrows / pillars pushing down
        for (i in 0 until 5) {
            val x = cx + (i - 2) * sw * 0.18f
            val y = CutDraw.lerp(cy - sh * 1.1f, cy - sh * 0.45f, drop)
            val p = Path()
            p.moveTo(x, y + 26f * d)
            p.lineTo(x - 13f * d, y)
            p.lineTo(x + 13f * d, y)
            p.close()
            canvas.drawPath(p, CutDraw.fill(pink, (200 * fade * drop).toInt().coerceIn(0, 200)))
        }
        AnimeFx.speedLines(canvas, cx, cy, sw * 0.5f, sw * 0.95f, 16, purple, (150 * drop * fade).toInt(), phase = 0f)
        AnimeFx.ring(canvas, cx, cy, sw * (0.45f + (1f - drop) * 0.3f), purple, 4f * d, (210 * fade).toInt(), 0.8f)
    }
}

/** Pause 3: golden chains shoot across the card and lock with a bright seal flash. */
private class ChainBind(a: Activity, s: Snapshot) : AnimeSnapEffect(900, a, s) {
    override fun draw(canvas: Canvas, t: Float) {
        val gold = 0xFFF59E0B.toInt()
        val dark = 0xFF3B2A08.toInt()
        val shoot = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.38f))
        val lock = CutDraw.easeOutBack(CutDraw.seg(t, 0.36f, 0.52f))
        val fade = 1f - CutDraw.seg(t, 0.68f, 1f)
        for (row in 0 until 3) {
            val yy = cy + (row - 1) * sh * 0.36f
            val x1 = cx - sw * 0.9f
            val x2 = CutDraw.lerp(x1, cx + sw * 0.9f, shoot)
            // chain line
            canvas.drawLine(x1, yy, x2, yy, CutDraw.stroke(dark, 7f * d).also { it.alpha = (240 * fade).toInt().coerceIn(0, 240) })
            canvas.drawLine(x1, yy, x2, yy, CutDraw.stroke(gold, 3f * d).also { it.alpha = (245 * fade).toInt().coerceIn(0, 245) })
            // chain links
            var lx = x1
            var idx = 0
            while (lx < x2 - 6f * d) {
                val lw = 18f * d
                canvas.drawRoundRect(RectF(lx, yy - 8f * d, lx + lw, yy + 8f * d), 7f * d, 7f * d,
                    CutDraw.stroke(gold, 3f * d).also { it.alpha = (235 * fade).toInt().coerceIn(0, 235) })
                lx += lw * 0.8f
                idx++
            }
        }
        // central padlock
        val pcx = cx
        val pcy = cy
        val pw = 46f * d * lock
        val ph = 38f * d * lock
        canvas.drawRoundRect(RectF(pcx - pw / 2f, pcy - ph * 0.2f, pcx + pw / 2f, pcy + ph * 0.8f), 8f * d, 8f * d, CutDraw.fill(dark, (245 * fade).toInt().coerceIn(0, 245)))
        canvas.drawRoundRect(RectF(pcx - pw / 2f, pcy - ph * 0.2f, pcx + pw / 2f, pcy + ph * 0.8f), 8f * d, 8f * d, CutDraw.stroke(gold, 3.5f * d).also { it.alpha = (245 * fade).toInt().coerceIn(0, 245) })
        canvas.drawArc(RectF(pcx - pw * 0.3f, pcy - ph * 0.78f, pcx + pw * 0.3f, pcy + ph * 0.1f), 180f, 180f, false,
            CutDraw.stroke(gold, 5f * d).also { it.alpha = (245 * fade).toInt().coerceIn(0, 245) })
        canvas.drawCircle(pcx, pcy + ph * 0.2f, 6f * d * lock, CutDraw.fill(gold, (255 * fade).toInt().coerceIn(0, 255)))
        // lock shock ring
        val rp = CutDraw.seg(t, 0.4f, 0.75f)
        if (rp > 0f && rp < 1f) {
            AnimeFx.ring(canvas, pcx, pcy, sw * (0.2f + rp * 0.6f), gold, 5f * d * (1f - rp), (230 * (1f - rp)).toInt())
            AnimeFx.sparks(canvas, pcx, pcy, 16, sw * 0.6f * rp, gold, (220 * (1f - rp)).toInt(), seed = 8f)
        }
        AnimeFx.glow(canvas, pcx, pcy, sw * 0.5f, gold, (100 * fade * shoot).toInt())
    }
}

/** Pause 4: concentric blue time rings hang suspended with glitch bars holding the frame. */
private class StasisRipple(a: Activity, s: Snapshot) : AnimeSnapEffect(850, a, s) {
    override fun draw(canvas: Canvas, t: Float) {
        val cyan = 0xFF06B6D4.toInt()
        val white = 0xFFECFEFF.toInt()
        val open = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.3f))
        val fade = 1f - CutDraw.seg(t, 0.68f, 1f)
        // suspended ripple rings
        for (i in 0 until 4) {
            val r = sw * (0.28f + i * 0.14f) * open + sin(t * 30f + i) * 2f * d
            AnimeFx.ring(canvas, cx, cy, r, if (i % 2 == 0) cyan else white, (4f - i * 0.5f) * d, ((200 - i * 30) * fade).toInt().coerceIn(0, 200), 0.55f)
        }
        // glitch scan bars
        for (i in 0 until 7) {
            val yy = cy - sh * 0.6f + (i / 7f) * sh * 1.2f
            val shift = sin(t * 26f + i * 1.9f) * 26f * d
            val bw = sw * (0.9f + 0.15f * sin(i + t * 12f))
            canvas.drawRect(cx - bw / 2f + shift, yy, cx + bw / 2f + shift, yy + 4f * d,
                CutDraw.fill(cyan, (130 * fade * open).toInt().coerceIn(0, 130)))
        }
        AnimeFx.glowOval(canvas, cx, cy, sw * 0.6f, sh * 0.7f, cyan, (80 * fade).toInt())
        AnimeFx.speedLines(canvas, cx, cy, sw * 0.6f, sw * 0.9f, 14, cyan, (130 * fade * open).toInt(), phase = 0f)
        val fl = if (t < 0.2f) 1f - t / 0.2f else 0f
        if (fl > 0f) AnimeFx.flash(canvas, white, (110 * fl).toInt())
    }
}

/** Resume 0: orange flames burst under the card with upward speed lines. */
private class FlameBoost(a: Activity, s: Snapshot) : AnimeSnapEffect(850, a, s) {
    override fun draw(canvas: Canvas, t: Float) {
        val orange = 0xFFF97316.toInt()
        val yellow = 0xFFFDE047.toInt()
        val ignite = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.4f))
        val fade = 1f - CutDraw.seg(t, 0.6f, 1f)
        AnimeFx.glowOval(canvas, cx, cy + sh * 0.2f, sw * 0.6f, sh * 0.75f, orange, (150 * fade).toInt())
        for (i in 0 until 9) {
            val fx = cx + (i - 4) * sw * 0.11f + sin(t * 14f + i) * 6f * d
            val base = cy + sh * 0.48f
            val h = (sh * (0.5f + 0.4f * ignite) + sin(t * 22f + i * 2f) * 12f * d).coerceAtLeast(12f)
            AnimeFx.flame(canvas, fx, base, (16f + i % 3 * 4f) * d, h, if (i % 2 == 0) orange else yellow, (210 * fade * ignite).toInt(), seed = i * 2.1f + t * 10f)
        }
        AnimeFx.speedLines(canvas, cx, cy, sh * 0.3f, sh * 1.1f, 18, yellow, (160 * fade * ignite).toInt(), phase = t)
        AnimeFx.sparks(canvas, cx, cy + sh * 0.3f, 18, sw * 0.7f * ignite, orange, (210 * fade).toInt(), seed = 7f)
        AnimeFx.ring(canvas, cx, cy + sh * 0.42f, sw * (0.25f + ignite * 0.55f), orange, 4f * d * (1f - ignite * 0.6f), (200 * fade).toInt(), 0.3f)
        if (t < 0.18f) AnimeFx.flash(canvas, 0xFFFFF7ED.toInt(), (100 * (1f - t / 0.18f)).toInt())
    }
}

/** Resume 1: green wind arcs whirl around the card and blow petals loose. */
private class WindRelease(a: Activity, s: Snapshot) : AnimeSnapEffect(900, a, s) {
    override fun draw(canvas: Canvas, t: Float) {
        val green = 0xFF34D399.toInt()
        val mint = 0xFFA7F3D0.toInt()
        val blow = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.55f))
        val fade = 1f - CutDraw.seg(t, 0.62f, 1f)
        AnimeFx.glowOval(canvas, cx, cy, sw * 0.65f, sh * 0.7f, green, (110 * fade).toInt())
        for (i in 0 until 6) {
            val ang = t * 420f + i * 60f
            val r = sw * (0.35f + 0.25f * (i % 3) / 2f) * (0.6f + blow * 0.5f)
            AnimeFx.slashArc(canvas, cx, cy, r, ang, 78f, (4f + i % 2 * 2f) * d, if (i % 2 == 0) green else mint, (220 * fade).toInt())
        }
        // gust streaks rushing right
        for (i in 0 until 9) {
            val f = ((t * 1.8f + i * 0.13f) % 1f)
            val yy = cy - sh * 0.55f + (i / 9f) * sh * 1.1f
            val x = CutDraw.lerp(cx - sw, cx + sw, f)
            AnimeFx.slashLine(canvas, x, yy, x + sw * 0.35f, yy - 8f * d, 2.5f * d, mint, ((180 * (1f - f)) * fade).toInt().coerceIn(0, 180))
        }
        for (i in 0 until 10) {
            val f = ((t * 1.3f + i * 0.17f) % 1f)
            val px = cx + (i - 4.5f) * sw * 0.14f + f * sw * 0.6f
            val py = cy + sin(f * 9f + i) * sh * 0.35f
            AnimeFx.petal(canvas, px, py, 6f * d, f * 500f, mint, (190 * fade * (1f - f * 0.5f)).toInt().coerceIn(0, 190))
        }
        AnimeFx.ring(canvas, cx, cy, sw * (0.3f + blow * 0.45f), green, 3.5f * d * (1f - blow * 0.6f), (200 * fade).toInt(), 0.7f)
    }
}

/** Resume 2: violet lightning arcs crackle around the card and it streaks forward with speed lines. */
private class LightningDash(a: Activity, s: Snapshot) : AnimeSnapEffect(850, a, s) {
    override fun draw(canvas: Canvas, t: Float) {
        val violet = 0xFF8B5CF6.toInt()
        val cyan = 0xFF67E8F9.toInt()
        val dash = CutDraw.easeIn(CutDraw.seg(t, 0f, 0.45f))
        val fade = 1f - CutDraw.seg(t, 0.6f, 1f)
        AnimeFx.glowOval(canvas, cx, cy, sw * (0.5f + dash * 0.3f), sh * 0.75f, violet, (140 * fade).toInt())
        // horizontal speed lines
        for (i in 0 until 12) {
            val yy = cy - sh * 0.5f + (i / 12f) * sh
            val f = ((t * 2.4f + i * 0.21f) % 1f)
            val x = CutDraw.lerp(cx - sw, cx + sw, f)
            AnimeFx.slashLine(canvas, x, yy, x + sw * (0.25f + (i % 3) * 0.12f), yy, 2.5f * d, if (i % 2 == 0) violet else cyan, ((190 * (1f - f)) * fade).toInt().coerceIn(0, 190))
        }
        // crackling arcs
        for (i in 0 until 7) {
            val ang = arad(i * 51f + t * 160f)
            val x1 = cx + cos(ang) * sw * 0.35f
            val y1 = cy + sin(ang) * sh * 0.35f
            val x2 = cx + cos(ang) * sw * (0.55f + 0.2f * dash)
            val y2 = cy + sin(ang) * sh * (0.55f + 0.2f * dash)
            CutDraw.lightning(canvas, x1, y1, x2, y2, i * 1.9f + t * 40f, 3f * d, if (i % 2 == 0) violet else cyan, (230 * fade).toInt())
        }
        // forward chevrons
        for (i in 0 until 3) {
            val x = cx + sw * (0.3f + i * 0.18f) * dash
            val p = Path()
            p.moveTo(x, cy - 16f * d)
            p.lineTo(x + 14f * d, cy)
            p.lineTo(x, cy + 16f * d)
            canvas.drawPath(p, CutDraw.stroke(cyan, 4f * d).also { it.alpha = ((200 - i * 40) * fade).toInt().coerceIn(0, 200) })
        }
        AnimeFx.sparks(canvas, cx, cy, 16, sw * 0.75f * dash, violet, (210 * fade).toInt(), seed = 11f)
        val fl = if (t < 0.16f) 1f - t / 0.16f else 0f
        if (fl > 0f) AnimeFx.flash(canvas, 0xFFF5F3FF.toInt(), (120 * fl).toInt())
    }
}

/** Resume 3: the ice shell shatters outward in bright shards and a cyan burst. */
private class AnimeThawBurst(a: Activity, s: Snapshot) : AnimeSnapEffect(900, a, s) {
    override fun draw(canvas: Canvas, t: Float) {
        val ice = 0xFFBAE6FD.toInt()
        val white = 0xFFFFFFFF.toInt()
        val burst = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.5f))
        val fade = 1f - CutDraw.seg(t, 0.6f, 1f)
        AnimeFx.glow(canvas, cx, cy, sw * (0.3f + burst * 0.5f), ice, (170 * fade).toInt())
        // ice shards flying out
        for (i in 0 until 18) {
            val ang = arad(i * 20f + sin(i * 2.7f) * 12f)
            val dist = sw * (0.25f + burst * 0.75f) * (0.6f + 0.4f * abs(cos(i * 1.3f)))
            val px = cx + cos(ang) * dist
            val py = cy + sin(ang) * dist * 0.65f + burst * burst * sh * 0.35f
            canvas.save()
            canvas.translate(px, py)
            canvas.rotate(i * 43f + burst * 220f)
            val sz = (7f + i % 4 * 3f) * d * (1f - burst * 0.4f)
            val p = Path()
            p.moveTo(0f, -sz)
            p.lineTo(sz * 0.6f, 0f)
            p.lineTo(0f, sz)
            p.lineTo(-sz * 0.6f, 0f)
            p.close()
            canvas.drawPath(p, CutDraw.fill(white, (220 * fade).toInt().coerceIn(0, 220)))
            canvas.drawPath(p, CutDraw.stroke(ice, 1.6f * d).also { it.alpha = (240 * fade).toInt().coerceIn(0, 240) })
            canvas.restore()
        }
        AnimeFx.ring(canvas, cx, cy, sw * (0.25f + burst * 0.65f), white, 4f * d * (1f - burst * 0.7f), (220 * fade).toInt(), 0.8f)
        AnimeFx.sparks(canvas, cx, cy, 20, sw * 0.8f * burst, ice, (220 * fade).toInt(), seed = 5f)
        val fl = if (t in 0.05f..0.35f) 1f - CutDraw.seg(t, 0.05f, 0.35f) else 0f
        if (fl > 0f) AnimeFx.flash(canvas, 0xFFF0F9FF.toInt(), (160 * fl).toInt())
    }
}

/** Resume 4: a golden awakening aura rises with a pulsing halo and rising light motes. */
private class AwakenAura(a: Activity, s: Snapshot) : AnimeSnapEffect(950, a, s) {
    override fun draw(canvas: Canvas, t: Float) {
        val gold = 0xFFFBBF24.toInt()
        val white = 0xFFFFFFFF.toInt()
        val rise = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.45f))
        val fade = 1f - CutDraw.seg(t, 0.65f, 1f)
        AnimeFx.glowOval(canvas, cx, cy, sw * (0.5f + rise * 0.35f), sh * (0.65f + rise * 0.35f), gold, (150 * fade).toInt())
        AnimeFx.aura(canvas, cx, cy, sw * 0.58f, sh * 0.7f, gold, (200 * fade).toInt(), t, count = 10)
        // rotating halo ring behind the card
        AnimeFx.magicCircle(canvas, cx, cy, sw * (0.4f + rise * 0.15f), white, (180 * fade).toInt(), rot = t * 90f, squashY = 0.85f)
        // rising golden motes
        for (i in 0 until 16) {
            val f = ((t * 1.5f + i * 0.09f) % 1f)
            val px = cx + (i - 7.5f) * sw * 0.08f + sin(t * 7f + i) * 8f * d
            val py = cy + sh * 0.5f - f * sh * 1.6f
            CutDraw.sparkle(canvas, px, py, (5f + i % 3 * 2f) * d * (1f - f * 0.5f), gold, (230 * fade * (1f - f * 0.6f)).toInt().coerceIn(0, 230))
        }
        AnimeFx.ring(canvas, cx, cy + sh * 0.45f, sw * (0.25f + rise * 0.55f), white, 4f * d * (1f - rise * 0.6f), (210 * fade).toInt(), 0.3f)
        val fl = if (t < 0.2f) 1f - t / 0.2f else 0f
        if (fl > 0f) AnimeFx.flash(canvas, 0xFFFFFBEB.toInt(), (120 * fl).toInt())
    }
}

/** Copy 0: shadow clones fan out from the card as translucent afterimages and snap back. */
private class CloneJutsu(a: Activity, s: Snapshot) : AnimeSnapEffect(900, a, s) {
    override fun draw(canvas: Canvas, t: Float) {
        val blue = 0xFF60A5FA.toInt()
        val spread = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.42f))
        val back = CutDraw.easeIn(CutDraw.seg(t, 0.58f, 0.92f))
        val fade = 1f - CutDraw.seg(t, 0.82f, 1f)
        val k = spread - back
        AnimeFx.glowOval(canvas, cx, cy, sw * 0.8f, sh * 0.8f, blue, (90 * (k * fade)).toInt().coerceIn(0, 90))
        // afterimages to both sides
        for (i in intArrayOf(-2, -1, 1, 2)) {
            val ox = cx + i * sw * 0.42f * k
            val oy = cy - abs(i.toFloat()) * 10f * d * k + sin(t * 12f + i) * 4f * d
            val al = ((150 - abs(i.toFloat()) * 35) * fade).toInt().coerceIn(0, 150)
            drawSnap(canvas, ox, oy, rot = i * 5f * k, scale = 1f - abs(i.toFloat()) * 0.06f * k, alpha = al)
            // smoke puff behind each clone
            if (k > 0.25f) {
                AnimeFx.glow(canvas, ox, oy + sh * 0.3f, 34f * d, 0xFFFFFFFF.toInt(), (70 * k * fade).toInt())
            }
        }
        // puff clouds at the base
        for (i in 0 until 5) {
            val f = ((t * 1.4f + i * 0.2f) % 1f)
            val px = cx + (i - 2) * sw * 0.25f * spread
            val py = cy + sh * (0.35f + f * 0.25f)
            CutDraw.cloud(canvas, px, py, sw * 0.12f * (1f - f * 0.3f), 0xFFFFFFFF.toInt(), (120 * (1f - f) * fade).toInt().coerceIn(0, 120))
        }
        // focus glint on the original
        val pop = sin(CutDraw.seg(t, 0.05f, 0.5f) * PI).toFloat().coerceAtLeast(0f)
        if (pop > 0f) CutDraw.star(canvas, cx, cy, sw * 0.3f * pop, sw * 0.08f * pop, 4, 0f, 0xFFFFFFFF.toInt(), (180 * pop * fade).toInt())
    }
}

/** Copy 1: a scroll unrolls with a seal circle and two card copies slide out. */
private class ScrollSeal(a: Activity, s: Snapshot) : AnimeSnapEffect(950, a, s) {
    override fun draw(canvas: Canvas, t: Float) {
        val gold = 0xFFD97706.toInt()
        val cream = 0xFFFEF3C7.toInt()
        val roll = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.4f))
        val slide = CutDraw.easeOut(CutDraw.seg(t, 0.3f, 0.75f))
        val fade = 1f - CutDraw.seg(t, 0.74f, 1f)
        val scrollW = sw * 0.85f * roll
        val scrollH = sh * 0.85f
        // unrolled scroll sheet behind
        canvas.drawRoundRect(RectF(cx - scrollW / 2f, cy - scrollH / 2f, cx + scrollW / 2f, cy + scrollH / 2f), 8f * d, 8f * d, CutDraw.fill(cream, (235 * fade).toInt().coerceIn(0, 235)))
        // scroll rods
        for (side in intArrayOf(-1, 1)) {
            val rx = cx + side * (scrollW / 2f + 5f * d)
            canvas.drawRoundRect(RectF(rx - 6f * d, cy - scrollH * 0.56f, rx + 6f * d, cy + scrollH * 0.56f), 5f * d, 5f * d, CutDraw.fill(gold, (250 * fade).toInt().coerceIn(0, 250)))
        }
        // seal circle in the middle
        AnimeFx.magicCircle(canvas, cx, cy, sw * 0.32f * roll, gold, (180 * roll * fade).toInt(), rot = t * 80f, squashY = 0.75f)
        // two copies sliding out left and right
        for (side in intArrayOf(-1, 1)) {
            val ox = cx + side * sw * 0.55f * slide
            val al = (150 - 40 * slide).toInt().coerceAtLeast(0)
            drawSnap(canvas, ox, cy, rot = side * 8f * slide, scale = 0.8f, alpha = ((al * fade).toInt()).coerceIn(0, 255))
        }
        // sparkles popping from the scroll edges
        AnimeFx.sparks(canvas, cx, cy, 14, sw * 0.6f * roll, gold, (210 * fade).toInt(), seed = 12f)
        AnimeFx.ring(canvas, cx, cy, sw * (0.2f + roll * 0.35f), gold, 3f * d, (190 * fade).toInt(), 0.7f)
        val fl = if (t in 0.28f..0.52f) 1f - CutDraw.seg(t, 0.28f, 0.52f) else 0f
        if (fl > 0f) AnimeFx.flash(canvas, cream, (100 * fl).toInt())
    }
}

/** Copy 2: the card reflection splits into mirror shards that reform as copies and rejoin. */
private class MirrorSplit(a: Activity, s: Snapshot) : AnimeSnapEffect(900, a, s) {
    override fun draw(canvas: Canvas, t: Float) {
        val cyan = 0xFF22D3EE.toInt()
        val white = 0xFFFFFFFF.toInt()
        val split = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.45f))
        val back = CutDraw.easeIn(CutDraw.seg(t, 0.6f, 0.94f))
        val fade = 1f - CutDraw.seg(t, 0.84f, 1f)
        val k = split - back
        AnimeFx.glowOval(canvas, cx, cy, sw * 0.75f, sh * 0.8f, cyan, (110 * k * fade).toInt().coerceIn(0, 110))
        // four mirror copies rotated around the centre
        for (i in 0 until 4) {
            val ang = arad(i * 90f + 45f)
            val ox = cx + cos(ang) * sw * 0.36f * k
            val oy = cy + sin(ang) * sh * 0.42f * k
            val scale = 1f - 0.34f * k
            val al = (130 * fade).toInt().coerceIn(0, 130)
            drawSnap(canvas, ox, oy, rot = (i * 90f + 45f) * 0.25f * k, scale = scale, alpha = al)
            // mirror edge highlight
            canvas.drawLine(ox - sw * 0.2f * scale, oy - sh * 0.36f * scale, ox + sw * 0.2f * scale, oy - sh * 0.36f * scale,
                CutDraw.stroke(white, 2f * d).also { it.alpha = ((180 * k) * fade).toInt().coerceIn(0, 180) })
        }
        // diamond flash lines
        for (i in 0 until 4) {
            val ang = arad(i * 45f)
            CutDraw.sparkle(canvas, cx + cos(ang) * sw * 0.55f * split, cy + sin(ang) * sh * 0.55f * split, 10f * d * split, cyan, (220 * fade).toInt())
        }
        AnimeFx.ring(canvas, cx, cy, sw * (0.3f + split * 0.45f), cyan, 3.5f * d * (1f - split * 0.5f), (200 * k * fade).toInt().coerceIn(0, 200), 0.8f)
        val fl = if (t < 0.18f) 1f - t / 0.18f else 0f
        if (fl > 0f) AnimeFx.flash(canvas, 0xFFECFEFF.toInt(), (110 * fl).toInt())
    }
}

/** Copy 3: rune circle rotates over the card while data motes stream off it. */
private class DataRune(a: Activity, s: Snapshot) : AnimeSnapEffect(900, a, s) {
    override fun draw(canvas: Canvas, t: Float) {
        val emerald = 0xFF10B981.toInt()
        val mint = 0xFF6EE7B7.toInt()
        val scan = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.4f))
        val fade = 1f - CutDraw.seg(t, 0.68f, 1f)
        AnimeFx.glowOval(canvas, cx, cy, sw * 0.7f, sh * 0.75f, emerald, (100 * fade).toInt())
        AnimeFx.magicCircle(canvas, cx, cy, sw * (0.36f + scan * 0.12f), emerald, (220 * fade).toInt(), rot = t * 220f, squashY = 0.8f)
        // scan beam sweeping vertically
        val beamT = (t * 1.9f) % 1f
        val by = CutDraw.lerp(cy - sh / 2f, cy + sh / 2f, beamT)
        canvas.drawRect(cx - sw * 0.55f, by - 2.5f * d, cx + sw * 0.55f, by + 2.5f * d, CutDraw.fill(mint, (220 * fade).toInt().coerceIn(0, 220)))
        AnimeFx.glowOval(canvas, cx, by, sw * 0.6f, 24f * d, mint, (120 * fade).toInt())
        // data motes rising from the card
        for (i in 0 until 12) {
            val f = ((t * 1.7f + i * 0.13f) % 1f)
            val px = cx + (i - 5.5f) * sw * 0.09f
            val py = cy + sh * 0.3f - f * sh * 1.0f
            val w = (5f + i % 3 * 3f) * d
            canvas.drawRect(px - w, py - 2f * d, px + w, py + 2f * d, CutDraw.fill(if (i % 2 == 0) emerald else mint, (210 * fade * (1f - f)).toInt().coerceIn(0, 210)))
        }
        // corner brackets lock on
        val br = 18f * d
        val l = cx - sw * 0.52f
        val r = cx + sw * 0.52f
        val tp = cy - sh * 0.56f
        val bt = cy + sh * 0.56f
        val p = CutDraw.stroke(mint, 3f * d).also { it.alpha = (220 * fade * scan).toInt().coerceIn(0, 220) }
        canvas.drawLine(l, tp, l + br, tp, p); canvas.drawLine(l, tp, l, tp + br, p)
        canvas.drawLine(r, tp, r - br, tp, p); canvas.drawLine(r, tp, r, tp + br, p)
        canvas.drawLine(l, bt, l + br, bt, p); canvas.drawLine(l, bt, l, bt - br, p)
        canvas.drawLine(r, bt, r - br, bt, p); canvas.drawLine(r, bt, r, bt - br, p)
        AnimeFx.ring(canvas, cx, cy, sw * (0.35f + scan * 0.3f), emerald, 3f * d, (190 * fade).toInt(), 0.7f)
    }
}

/** Copy 4: a dark shadow silhouette rises behind the card and peels off as the copy. */
private class ShadowCopy(a: Activity, s: Snapshot) : AnimeSnapEffect(900, a, s) {
    override fun draw(canvas: Canvas, t: Float) {
        val violet = 0xFF7C3AED.toInt()
        val dark = 0xFF12081F.toInt()
        val rise = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.42f))
        val peel = CutDraw.easeOut(CutDraw.seg(t, 0.42f, 0.8f))
        val fade = 1f - CutDraw.seg(t, 0.72f, 1f)
        AnimeFx.glowOval(canvas, cx, cy, sw * 0.75f, sh * 0.85f, violet, (130 * fade * rise).toInt().coerceIn(0, 130))
        // shadow silhouette growing behind
        val shadowH = sh * (0.6f + rise * 0.55f)
        canvas.drawRoundRect(RectF(cx - sw * 0.46f, cy + sh * 0.42f - shadowH, cx + sw * 0.46f, cy + sh * 0.42f), 16f * d, 16f * d,
            CutDraw.fill(dark, (200 * fade * rise).toInt().coerceIn(0, 200)))
        // dark tendrils lifting from the shadow
        for (i in 0 until 6) {
            val bx = cx + (i - 2.5f) * sw * 0.14f
            val h = sh * (0.5f + sin(t * 10f + i * 1.4f) * 0.12f) * rise
            AnimeFx.flame(canvas, bx, cy + sh * 0.42f, 14f * d, h, dark, (150 * fade).toInt(), seed = i * 2f + t * 5f)
        }
        // purple copy that peels off upward and tilts away
        val ox = cx + sw * 0.28f * peel
        val oy = cy - sh * 0.32f * peel
        drawSnap(canvas, ox, oy, rot = -18f * peel, scale = 0.78f, alpha = ((150 - 60 * peel) * fade).toInt().coerceIn(0, 255))
        // purple rim light on the copy
        if (peel > 0.1f) {
            AnimeFx.glow(canvas, ox, oy, sw * 0.35f, violet, (100 * peel * fade).toInt().coerceIn(0, 100))
        }
        AnimeFx.ring(canvas, cx, cy + sh * 0.42f, sw * (0.25f + rise * 0.5f), violet, 3.5f * d, (200 * fade).toInt(), 0.28f)
        AnimeFx.embers(canvas, cx, cy, 16, sw * 0.8f, CutDraw.seg(t, 0.2f, 1f), violet, (200 * fade).toInt(), seed = 9f)
    }
}

private fun abs(v: Float): Float = kotlin.math.abs(v)
