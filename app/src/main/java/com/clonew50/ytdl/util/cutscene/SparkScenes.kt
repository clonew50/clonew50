package com.clonew50.ytdl.util.cutscene

import android.app.Activity
import android.graphics.Canvas
import android.graphics.Path
import android.graphics.RectF
import com.clonew50.ytdl.util.cutscene.CutSceneFx.Snapshot

/**
 * Short non-destructive scenes: download-started bursts, pause stasis, resume
 * thaw and copy scan. They never hide the underlying view.
 */
object SparkScenes {
    const val count = 4

    private fun centerOf(canvas: Canvas, snap: Snapshot?): Pair<Float, Float> =
        if (snap != null && snap.bitmap != null) snap.cx to snap.cy else canvas.width / 2f to canvas.height * 0.45f

    fun celebrate(index: Int, activity: Activity, snap: Snapshot?): CutSceneEffect = when (index) {
        0 -> ShockBurst(activity, snap)
        1 -> Fireworks(activity, snap)
        2 -> LightningStrike(activity, snap)
        else -> EnergyPortal(activity, snap)
    }

    fun pause(index: Int, activity: Activity, snap: Snapshot): CutSceneEffect = when (index) {
        0 -> StasisFreeze(activity, snap)
        else -> GravityLock(activity, snap)
    }

    fun resume(index: Int, activity: Activity, snap: Snapshot): CutSceneEffect = when (index) {
        0 -> ThawBurst(activity, snap)
        else -> ThrusterIgnite(activity, snap)
    }

    fun copy(index: Int, activity: Activity, snap: Snapshot): CutSceneEffect = when (index % 3) {
        0 -> HoloScan(activity, snap)
        1 -> DataStream(activity, snap)
        else -> CloneStamp(activity, snap)
    }
}

private open class SnapshotEffect(
    durationMs: Long,
    protected val activity: Activity,
    protected val snap: Snapshot?
) : CutSceneEffect(durationMs, cinematic = false) {
    protected val d: Float = activity.resources.displayMetrics.density
    override fun onDone() {
        snap?.recycle()
    }
    protected fun dim(canvas: Canvas, cx: Float, cy: Float, radius: Float, color: Int, alpha: Int) {
        if (alpha <= 0) return
        val p = CutDraw.fill(color).apply {
            this.alpha = alpha.coerceIn(0, 255)
            maskFilter = android.graphics.BlurMaskFilter(radius, android.graphics.BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawCircle(cx, cy, radius * 2f, p)
    }
}

/** Celebrate 0: comic-book shock burst radiating from the card. */
private class ShockBurst(a: Activity, s: Snapshot?) : SnapshotEffect(850, a, s) {
    override fun draw(canvas: Canvas, t: Float) {
        val (cx, cy) = if (snap != null && snap.bitmap != null) snap.cx to snap.cy else canvas.width / 2f to canvas.height * 0.45f
        val pop = CutDraw.easeOutBack(CutDraw.seg(t, 0f, 0.35f))
        val fade = 1f - CutDraw.seg(t, 0.55f, 1f)
        val alpha = (255 * fade).toInt().coerceIn(0, 255)
        val r = 90f * d * pop
        // comic burst polygon with alternating spikes
        val spikes = 12
        val path = Path()
        for (i in 0 until spikes * 2) {
            val ang = Math.toRadians((i * 180.0 / spikes - 90.0 + t * 40.0))
            val rad = if (i % 2 == 0) r else r * 0.46f
            val x = cx + kotlin.math.cos(ang).toFloat() * rad
            val y = cy + kotlin.math.sin(ang).toFloat() * rad * 0.8f
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        canvas.drawPath(path, CutDraw.fill(0xFFFFD23F.toInt(), alpha))
        canvas.drawPath(path, CutDraw.stroke(0xFFFF7A1A.toInt(), 4f * d).also { it.alpha = alpha })

        // flying sparks in warm colours
        for (i in 0 until 18) {
            val ang = Math.toRadians(i * 20.0 + 7.0)
            val dist = (60f + (i * 37 % 90)) * d * CutDraw.easeOut(CutDraw.seg(t, 0.05f, 0.9f))
            val px = cx + kotlin.math.cos(ang).toFloat() * dist
            val py = cy + kotlin.math.sin(ang).toFloat() * dist * 0.75f
            val col = when (i % 3) { 0 -> 0xFFFF4D6D.toInt(); 1 -> 0xFF35C8FF.toInt(); else -> 0xFF7CFFB2.toInt() }
            if (i % 2 == 0) CutDraw.star(canvas, px, py, 7f * d * fade, 3f * d * fade, 4, t * 260f + i * 20f, col, alpha)
            else canvas.drawCircle(px, py, 3.5f * d * fade, CutDraw.fill(col, alpha))
        }
        // central ring pulse
        val ringR = CutDraw.lerp(40f * d, 170f * d, CutDraw.easeOut(CutDraw.seg(t, 0f, 0.65f)))
        val ring = CutDraw.stroke(0xFFFFE27A.toInt(), (5f * fade) * d)
        ring.alpha = (220 * fade).toInt()
        canvas.drawCircle(cx, cy, ringR, ring)
    }
}

/** Celebrate 1: three firework rockets launch and blossom around the list. */
private class Fireworks(a: Activity, s: Snapshot?) : SnapshotEffect(1250, a, s) {
    private val palette = intArrayOf(0xFFFF5D8F.toInt(), 0xFF4DD8FF.toInt(), 0xFFFFD84D.toInt())

    override fun draw(canvas: Canvas, t: Float) {
        val (cx, cy) = if (snap != null && snap.bitmap != null) snap.cx to snap.cy else canvas.width / 2f to canvas.height * 0.45f
        val W = canvas.width.toFloat()
        for (i in 0 until 3) {
            val start = 0.04f + i * 0.14f
            val launchEnd = start + 0.22f
            if (t < start) continue
            val bx = W * (0.24f + i * 0.26f)
            val by = cy - snap?.height?.times(0.2f)?.toFloat().orZero() - (30f + i * 10f) * d
            val burstStart = cy + (60f + i * 12f) * d
            if (t < launchEnd) {
                val f = CutDraw.easeOut(CutDraw.seg(t, start, launchEnd))
                val y = CutDraw.lerp(burstStart, by, f)
                val col = palette[i]
                canvas.drawLine(bx, y + 26f * d, bx, y, CutDraw.stroke(0xFFFFE8B0.toInt(), 3.5f * d).also { it.alpha = 220 })
                canvas.drawCircle(bx, y, 4.5f * d, CutDraw.fill(col))
                // trail sparks
                for (k in 1..4) {
                    canvas.drawCircle(bx + kotlin.math.sin(k * 1.7f) * 5f * d, y + k * 7f * d, (2.5f - k * 0.4f) * d,
                        CutDraw.fill(0xFFFFC26B.toInt(), 170 - k * 30))
                }
            } else {
                val f = CutDraw.seg(t, launchEnd, 1f)
                val col = palette[i]
                val fade = 1f - CutDraw.seg(f, 0.55f, 1f)
                val radius = 56f * d * CutDraw.easeOut(CutDraw.seg(f, 0f, 0.45f))
                val alpha = (255 * fade).toInt().coerceIn(0, 255)
                val gravity = f * f * 34f * d
                for (k in 0 until 14) {
                    val ang = Math.toRadians(k * 360.0 / 14 + i * 11.0)
                    val streak = radius * (0.82f + 0.18f * ((k * 3) % 2))
                    val px = bx + kotlin.math.cos(ang).toFloat() * streak
                    val py = by + kotlin.math.sin(ang).toFloat() * streak + gravity
                    val tailX = bx + kotlin.math.cos(ang).toFloat() * streak * 0.65f
                    val tailY = by + kotlin.math.sin(ang).toFloat() * streak * 0.65f + gravity * 0.6f
                    canvas.drawLine(tailX, tailY, px, py, CutDraw.stroke(col, 3f * d).also { it.alpha = alpha })
                    canvas.drawCircle(px, py, 3.2f * d, CutDraw.fill(0xFFFFFFFF.toInt(), alpha))
                }
                if (f < 0.2f) {
                    canvas.drawCircle(bx, by, 22f * d * CutDraw.seg(f, 0f, 0.2f), CutDraw.fill(0xFFFFFFFF.toInt(), (170 * (1f - f * 5f)).toInt().coerceIn(0, 255)))
                }
            }
        }
    }

    private fun Float?.orZero(): Float = this ?: 0f
}

/** Celebrate 2: a jagged lightning bolt strikes the card with branching arcs and a flash. */
private class LightningStrike(a: Activity, s: Snapshot?) : SnapshotEffect(750, a, s) {
    override fun draw(canvas: Canvas, t: Float) {
        val (cx, cy) = if (snap != null && snap.bitmap != null) snap.cx to snap.cy else canvas.width / 2f to canvas.height * 0.45f
        val H = canvas.height.toFloat()
        val strikeIn = CutDraw.seg(t, 0f, 0.14f)
        val fade = 1f - CutDraw.seg(t, 0.45f, 1f)
        val flicker = if (t < 0.5f) (0.55f + 0.45f * kotlin.math.abs(kotlin.math.sin(t * 77f))) else 1f

        // white-blue flash over the card
        if (strikeIn > 0f) {
            val a = (120 * fade * flicker).toInt().coerceIn(0, 255)
            val fw = snap?.width?.times(1.15f) ?: 240f * d
            val fh = snap?.height?.times(1.2f) ?: 120f * d
            canvas.drawRoundRect(RectF(cx - fw / 2f, cy - fh / 2f, cx + fw / 2f, cy + fh / 2f), 18f * d, 18f * d,
                CutDraw.fill(0xFFD6F1FF.toInt(), a))
        }

        // main bolt from top of screen to the card
        val tipY = CutDraw.lerp(0f, cy, CutDraw.easeIn(strikeIn))
        val seed = (t * 37f).toInt()
        CutDraw.lightning(canvas, cx - 40f * d, -10f * d, cx, tipY, seed * 0.7f, 9f * d,
            0xFF7DD3FC.toInt(), (180 * fade).toInt().coerceIn(0, 255))
        CutDraw.lightning(canvas, cx - 40f * d, -10f * d, cx, tipY, seed * 0.7f, 4f * d,
            0xFFFFFFFF.toInt(), (255 * fade).toInt().coerceIn(0, 255))
        // two branches
        if (strikeIn > 0.3f) {
            val by = CutDraw.lerp(0f, cy, 0.55f)
            val grow = CutDraw.seg(strikeIn, 0.3f, 1f)
            CutDraw.lightning(canvas, cx - 12f * d, by, cx - 80f * d * grow, by + 90f * d * grow, seed * 1.3f, 3f * d,
                0xFFA5E8FF.toInt(), (220 * fade).toInt().coerceIn(0, 255))
            CutDraw.lightning(canvas, cx - 4f * d, by + 24f * d, cx + 70f * d * grow, by + 70f * d * grow, seed * 2.1f, 3f * d,
                0xFFA5E8FF.toInt(), (220 * fade).toInt().coerceIn(0, 255))
        }
        // impact glow and arcs around card
        if (t > 0.12f) {
            val ia = fade
            dim(canvas, cx, cy, 50f * d * ia, 0xFF4FC3FF.toInt(), (130 * ia).toInt())
            for (i in 0 until 6) {
                val ang = Math.toRadians(i * 60.0 + t * 360.0)
                val r1 = 34f * d
                val r2 = (64f + 14f * (i % 2)) * d
                canvas.drawLine(
                    cx + kotlin.math.cos(ang).toFloat() * r1, cy + kotlin.math.sin(ang).toFloat() * r1,
                    cx + kotlin.math.cos(ang + 0.3f).toFloat() * r2, cy + kotlin.math.sin(ang + 0.3f).toFloat() * r2,
                    CutDraw.stroke(0xFFDDF5FF.toInt(), 2.5f * d).also { it.alpha = (220 * ia).toInt().coerceIn(0, 255) }
                )
            }
        }
    }
}

/** Celebrate 3: a spinning mandala of energy rings expands and closes around the card. */
private class EnergyPortal(a: Activity, s: Snapshot?) : SnapshotEffect(1000, a, s) {
    override fun draw(canvas: Canvas, t: Float) {
        val (cx, cy) = if (snap != null && snap.bitmap != null) snap.cx to snap.cy else canvas.width / 2f to canvas.height * 0.45f
        val open = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.45f))
        val close = CutDraw.easeInOut(CutDraw.seg(t, 0.55f, 1f))
        val fade = 1f - CutDraw.seg(t, 0.72f, 1f)
        val rot = t * 260f
        val colA = 0xFF9C6BFF.toInt()
        val colB = 0xFF4DE8D0.toInt()
        for (ring in 0 until 3) {
            val base = (58f + ring * 26f) * d
            val r = base * (open - close * 0.7f)
            if (r <= 2f) continue
            val p = CutDraw.stroke(if (ring % 2 == 0) colA else colB, (4f - ring * 0.7f) * d)
            p.alpha = ((220 - ring * 40) * fade).toInt().coerceIn(0, 255)
            canvas.drawArc(RectF(cx - r, cy - r * 0.62f, cx + r, cy + r * 0.62f), rot * (1f + ring * 0.4f), 120f + ring * 35f, false, p)
            canvas.drawArc(RectF(cx - r, cy - r * 0.62f, cx + r, cy + r * 0.62f), rot * (1f + ring * 0.4f) + 180f, 90f + ring * 20f, false, p)
        }
        // orbiting motes
        val fadeI = fade
        for (i in 0 until 12) {
            val ang = Math.toRadians(i * 30.0 + rot)
            val r = (90f + 26f * kotlin.math.sin(i * 1.9f)) * d * open * (1f - close * 0.6f)
            val px = cx + kotlin.math.cos(ang).toFloat() * r
            val py = cy + kotlin.math.sin(ang).toFloat() * r * 0.62f
            CutDraw.sparkle(canvas, px, py, 7f * d * fadeI, if (i % 2 == 0) colB else 0xFFFFE27A.toInt(), (240 * fadeI).toInt().coerceIn(0, 255))
        }
        // core flash on open
        val core = 1f - CutDraw.seg(t, 0.1f, 0.4f)
        if (core > 0f) {
            dim(canvas, cx, cy, 46f * d * core, colB, (150 * core).toInt())
            CutDraw.star(canvas, cx, cy, 40f * d * core, 9f * d * core, 4, t * 180f, 0xFFFFFFFF.toInt(), (230 * core).toInt())
        }
    }
}

/** Pause 0: a crystalline stasis shell grows over the card, with frost crackles. */
private class StasisFreeze(a: Activity, s: Snapshot) : SnapshotEffect(900, a, s) {
    private val sn: Snapshot get() = snap!!
    override fun draw(canvas: Canvas, t: Float) {
        val grow = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.35f))
        val hold = CutDraw.seg(t, 0.35f, 0.75f)
        val fade = 1f - CutDraw.seg(t, 0.75f, 1f)
        val w = sn.width * grow
        val h = sn.height * grow
        val ice = 0xFFBDEBFF.toInt()
        // translucent ice sheet
        canvas.drawRoundRect(RectF(sn.cx - w / 2f, sn.cy - h / 2f, sn.cx + w / 2f, sn.cy + h / 2f),
            14f * d, 14f * d, CutDraw.fill(ice, (110 * fade).toInt().coerceIn(0, 255)))
        canvas.drawRoundRect(RectF(sn.cx - w / 2f, sn.cy - h / 2f, sn.cx + w / 2f, sn.cy + h / 2f),
            14f * d, 14f * d, CutDraw.stroke(0xFFE8FAFF.toInt(), 3f * d).also { it.alpha = (230 * fade).toInt().coerceIn(0, 235) })
        // frost crystal ticks at the corners
        val corners = arrayOf(
            floatArrayOf(-1f, -1f), floatArrayOf(1f, -1f), floatArrayOf(-1f, 1f), floatArrayOf(1f, 1f)
        )
        val tick = 16f * d * grow
        for (c in corners) {
            val px = sn.cx + c[0] * w / 2f
            val py = sn.cy + c[1] * h / 2f
            canvas.drawLine(px, py, px - c[0] * tick, py, CutDraw.stroke(0xFFFFFFFF.toInt(), 3f * d).also { it.alpha = (230 * fade).toInt().coerceIn(0, 235) })
            canvas.drawLine(px, py, px, py - c[1] * tick, CutDraw.stroke(0xFFFFFFFF.toInt(), 3f * d).also { it.alpha = (230 * fade).toInt().coerceIn(0, 235) })
            canvas.drawLine(px - c[0] * tick * 0.5f, py - c[1] * tick * 0.5f, px - c[0] * tick * 0.9f, py - c[1] * tick * 1.2f,
                CutDraw.stroke(ice, 2f * d).also { it.alpha = (200 * fade).toInt().coerceIn(0, 200) })
        }
        // six-arm snowflake emblem spinning in the middle
        val flakeA = (240 * (1f - CutDraw.seg(t, 0f, 0.18f) * 0f) * fade).toInt().coerceIn(0, 240)
        if (hold > 0f || grow > 0.6f) {
            val r = 18f * d * CutDraw.easeOutBack(CutDraw.seg(t, 0.15f, 0.45f))
            for (i in 0 until 6) {
                val ang = Math.toRadians(i * 60.0 + t * 30f)
                val ex = sn.cx + kotlin.math.cos(ang).toFloat() * r
                val ey = sn.cy + kotlin.math.sin(ang).toFloat() * r
                canvas.drawLine(sn.cx, sn.cy, ex, ey, CutDraw.stroke(ice, 2.6f * d).also { it.alpha = flakeA })
                val bx = sn.cx + kotlin.math.cos(ang).toFloat() * r * 0.6f
                val by = sn.cy + kotlin.math.sin(ang).toFloat() * r * 0.6f
                for (sgn in intArrayOf(-1, 1)) {
                    val bang = ang + sgn * Math.PI / 3
                    canvas.drawLine(bx, by, bx + kotlin.math.cos(bang).toFloat() * r * 0.32f, by + kotlin.math.sin(bang).toFloat() * r * 0.32f,
                        CutDraw.stroke(ice, 2f * d).also { it.alpha = flakeA })
                }
            }
        }
        // cold mist drifting off the shell
        for (i in 0 until 8) {
            val px = sn.cx + kotlin.math.sin(i * 2.1f + t * 2f) * sn.width * 0.56f
            val py = sn.cy - sn.height * 0.4f - ((t * 1.4f + i * 0.17f) % 1f) * sn.height * 0.5f
            canvas.drawCircle(px, py, (5f + i % 3 * 2f) * d, CutDraw.fill(ice, (80 * fade).toInt().coerceIn(0, 80)))
        }
    }
}

/** Pause 1: a gravity lock slams four clamps onto the card corners and locks with a beam. */
private class GravityLock(a: Activity, s: Snapshot) : SnapshotEffect(900, a, s) {
    private val sn: Snapshot get() = snap!!
    override fun draw(canvas: Canvas, t: Float) {
        val slam = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.3f))
        val lock = CutDraw.seg(t, 0.28f, 0.42f)
        val fade = 1f - CutDraw.seg(t, 0.72f, 1f)
        val a = (255 * fade).toInt().coerceIn(0, 255)
        val col = 0xFFFFB020.toInt()
        val w = sn.width / 2f
        val h = sn.height / 2f
        val off = CutDraw.lerp(70f * d, 0f, slam)
        val corners = arrayOf(
            floatArrayOf(-1f, -1f), floatArrayOf(1f, -1f), floatArrayOf(-1f, 1f), floatArrayOf(1f, 1f)
        )
        for (c in corners) {
            val px = sn.cx + c[0] * (w + off * 0.6f)
            val py = sn.cy + c[1] * (h + off * 0.6f)
            val br = 18f * d
            val bracket = CutDraw.stroke(col, 6f * d).also { it.alpha = a }
            canvas.drawLine(px, py, px - c[0] * br, py, bracket)
            canvas.drawLine(px, py, px, py - c[1] * br, bracket)
            canvas.drawCircle(px, py, 4f * d, CutDraw.fill(0xFFFFF3C4.toInt(), a))
        }
        // energy frame between clamps
        if (lock > 0f) {
            val p = CutDraw.stroke(col, 3f * d)
            p.alpha = (220 * lock * fade).toInt().coerceIn(0, 255)
            canvas.drawRect(sn.cx - w, sn.cy - h, sn.cx + w, sn.cy + h, p)
            // scan shimmer travelling down the frame
            val sy = sn.cy - h + ((t * 1.7f) % 1f) * sn.height
            canvas.drawRect(sn.cx - w, sy, sn.cx + w, sy + 3f * d, CutDraw.fill(0xFFFFE27A.toInt(), (170 * lock * fade).toInt().coerceIn(0, 255)))
        }
        // shock ring at the slam
        val ring = CutDraw.seg(t, 0.26f, 0.62f)
        if (ring > 0f && ring < 1f) {
            val r = Math.max(w, h) * (0.7f + ring * 0.8f)
            canvas.drawRoundRect(RectF(sn.cx - r, sn.cy - r, sn.cx + r, sn.cy + r), 24f * d, 24f * d,
                CutDraw.stroke(0xFFFFE27A.toInt(), 3f * d).also { it.alpha = (200 * (1f - ring)).toInt() })
        }
    }
}

/** Resume 0: the card blasts free of a stasis shell — shards fly out and a warm pulse blooms. */
private class ThawBurst(a: Activity, s: Snapshot) : SnapshotEffect(850, a, s) {
    private val sn: Snapshot get() = snap!!
    override fun draw(canvas: Canvas, t: Float) {
        val ex = CutDraw.easeOut(CutDraw.seg(t, 0f, 0.6f))
        val fade = 1f - CutDraw.seg(t, 0.4f, 1f)
        val alpha = (255 * fade).toInt().coerceIn(0, 255)
        // warm bloom behind the card
        dim(canvas, sn.cx, sn.cy, 60f * d * fade, 0xFFFFB347.toInt(), (150 * fade).toInt())
        // shards of ice flung outward
        for (i in 0 until 14) {
            val ang = Math.toRadians(i * 360.0 / 14 + 10.0)
            val dist = (50f + (i * 13 % 70)) * d * ex
            val px = sn.cx + kotlin.math.cos(ang).toFloat() * dist * 1.4f
            val py = sn.cy + kotlin.math.sin(ang).toFloat() * dist * 0.8f
            val size = (7f - (i % 3) * 1.5f) * d
            val path = Path()
            path.moveTo(px + size, py)
            path.lineTo(px - size * 0.5f, py - size * 0.7f)
            path.lineTo(px - size * 0.4f, py + size * 0.6f)
            path.close()
            canvas.drawPath(path, CutDraw.fill(0xFFBDEBFF.toInt(), alpha))
            canvas.drawPath(path, CutDraw.stroke(0xFFFFFFFF.toInt(), 1.5f * d).also { it.alpha = alpha })
        }
        // expanding warm ring
        val r = Math.max(sn.width, sn.height) * (0.4f + ex * 0.6f)
        canvas.drawRoundRect(RectF(sn.cx - r, sn.cy - r * 0.7f, sn.cx + r, sn.cy + r * 0.7f), 22f * d, 22f * d,
            CutDraw.stroke(0xFFFFD166.toInt(), (5f * fade) * d).also { it.alpha = (210 * fade).toInt().coerceIn(0, 210) })
        // upward motion streaks
        for (i in 0 until 6) {
            val x = sn.cx - sn.width * 0.4f + i * sn.width * 0.16f
            val y = sn.cy + sn.height * 0.5f - ((t * 1.6f + i * 0.12f) % 1f) * sn.height * 1.2f
            canvas.drawLine(x, y, x, y + 28f * d, CutDraw.stroke(0xFFFFE2A8.toInt(), 3f * d).also { it.alpha = (160 * fade).toInt() } )
        }
    }
}

/** Resume 1: twin thrusters ignite under the card and it blasts upward with flame trails. */
private class ThrusterIgnite(a: Activity, s: Snapshot) : SnapshotEffect(850, a, s) {
    private val sn: Snapshot get() = snap!!
    override fun draw(canvas: Canvas, t: Float) {
        val ignite = CutDraw.seg(t, 0f, 0.22f)
        val blast = CutDraw.easeOut(CutDraw.seg(t, 0.15f, 0.7f))
        val fade = 1f - CutDraw.seg(t, 0.55f, 1f)
        val alpha = (255 * fade).toInt().coerceIn(0, 255)
        val lift = blast * 46f * d * fade
        val cardTop = sn.cy - sn.height * 0.5f
        val cardBottom = sn.cy + sn.height * 0.5f

        // rising exhaust trails on both sides of the card
        for (i in intArrayOf(-1, 1)) {
            val x = sn.cx + i * sn.width * 0.32f
            val len = (70f * ignite + 40f * blast) * d
            val flame = Path()
            flame.moveTo(x - 12f * d, cardBottom)
            flame.quadTo(x - 8f * d, cardBottom + len * 0.6f, x + kotlin.math.sin(t * 40f) * 3f * d, cardBottom + len)
            flame.quadTo(x + 8f * d, cardBottom + len * 0.6f, x + 12f * d, cardBottom)
            flame.close()
            canvas.drawPath(flame, CutDraw.fill(0xFFFF7A1A.toInt(), (190 * fade).toInt().coerceIn(0, 190)))
            canvas.drawPath(flame, CutDraw.fill(0xFFFFE27A.toInt(), (230 * fade * ignite).toInt().coerceIn(0, 230)))
            // blue core
            canvas.drawLine(x, cardBottom, x, cardBottom + len * 0.6f, CutDraw.stroke(0xFF7DD3FC.toInt(), 4f * d).also { it.alpha = alpha })
        }
        // speed lines above card
        for (i in 0 until 5) {
            val x = sn.cx - sn.width * 0.38f + i * sn.width * 0.19f
            val y1 = cardTop - lift - 12f * d - ((t * 2f + i * 0.2f) % 1f) * 60f * d
            canvas.drawLine(x, y1, x, y1 - 26f * d, CutDraw.stroke(0xFFFFE2A8.toInt(), 2.5f * d).also { it.alpha = (180 * fade).toInt().coerceIn(0, 180) })
        }
        // ignition flash
        val fl = if (t < 0.28f) 1f - CutDraw.seg(t, 0.1f, 0.28f) else 0f
        if (fl > 0f) dim(canvas, sn.cx, cardBottom, 40f * d * fl, 0xFFFFB347.toInt(), (160 * fl).toInt())
    }
}

/** Copy 0: a holographic scan line sweeps the card top-to-bottom, leaving a cyan holo tint. */
private class HoloScan(a: Activity, s: Snapshot) : SnapshotEffect(750, a, s) {
    private val sn: Snapshot get() = snap!!
    override fun draw(canvas: Canvas, t: Float) {
        val sweep = CutDraw.easeInOut(CutDraw.seg(t, 0.05f, 0.62f))
        val fade = 1f - CutDraw.seg(t, 0.6f, 1f)
        val scanY = CutDraw.lerp(sn.cy - sn.height / 2f, sn.cy + sn.height / 2f, sweep)
        val cyan = 0xFF4DE8D0.toInt()
        val left = sn.cx - sn.width / 2f
        val right = sn.cx + sn.width / 2f
        // scanned portion flickers with a holographic tint and horizontal lines
        val top = sn.cy - sn.height / 2f
        if (scanY > top) {
            canvas.save()
            canvas.clipRect(left, top, right, scanY)
            canvas.drawRect(left, top, right, scanY, CutDraw.fill(cyan, (46 * fade).toInt().coerceIn(0, 46)))
            var ly = top
            while (ly < scanY) {
                canvas.drawLine(left, ly, right, ly, CutDraw.stroke(0xFFFFFFFF.toInt(), 1f * d).also { it.alpha = (60 * fade).toInt() })
                ly += 6f * d
            }
            canvas.restore()
        }
        // bright scan line
        canvas.drawRect(left, scanY - 3f * d, right, scanY + 3f * d, CutDraw.fill(0xFFFFFFFF.toInt(), (240 * fade).toInt().coerceIn(0, 240)))
        canvas.drawRect(left, scanY - 10f * d, right, scanY + 10f * d, CutDraw.fill(cyan, (90 * fade).toInt().coerceIn(0, 90)))
        // corner brackets pop when scan finishes
        val done = CutDraw.easeOutBack(CutDraw.seg(t, 0.5f, 0.8f))
        if (done > 0f) {
            val br = 20f * d * done
            val p = CutDraw.stroke(0xFFFFFFFF.toInt(), 3f * d).also { it.alpha = (255 * fade).toInt().coerceIn(0, 255) }
            for (c in arrayOf(floatArrayOf(-1f, -1f), floatArrayOf(1f, -1f), floatArrayOf(-1f, 1f), floatArrayOf(1f, 1f))) {
                val px = sn.cx + c[0] * sn.width / 2f
                val py = sn.cy + c[1] * sn.height / 2f
                canvas.drawLine(px, py, px - c[0] * br, py, p)
                canvas.drawLine(px, py, px, py - c[1] * br, p)
            }
            CutDraw.sparkle(canvas, sn.cx + sn.width * 0.28f, sn.cy - sn.height * 0.28f, 14f * d * done * fade, 0xFFFFFFFF.toInt(), (255 * done * fade).toInt().coerceIn(0, 255))
        }
    }
}

/** Copy 1: streams of binary glyphs and data motes rise out of the card into the air. */
private class DataStream(a: Activity, s: Snapshot) : SnapshotEffect(800, a, s) {
    private val sn: Snapshot get() = snap!!
    override fun draw(canvas: Canvas, t: Float) {
        val rise = CutDraw.seg(t, 0f, 0.85f)
        val fade = 1f - CutDraw.seg(t, 0.6f, 1f)
        val green = 0xFF7CFFB2.toInt()
        val paint = CutDraw.stroke(green, 2.4f * d)
        paint.alpha = (230 * fade).toInt().coerceIn(0, 230)
        // vertical columns of "bits" climbing out of the card
        for (col in 0 until 7) {
            val x = sn.cx - sn.width * 0.45f + col * sn.width * 0.15f
            val speed = 0.7f + (col % 3) * 0.28f
            for (row in 0 until 5) {
                val f = ((t * speed + row * 0.21f + col * 0.13f) % 1f)
                val y = sn.cy + sn.height * 0.42f - f * (sn.height + 56f * d)
                val a = (230 * fade * (1f - f * 0.7f) * CutDraw.seg(t, 0f, 0.15f)).toInt().coerceIn(0, 230)
                val bit = if ((row + col) % 2 == 0) "1" else "0"
                val tp = android.graphics.Paint(paint).also { it.alpha = a; it.textSize = 13f * d; it.textAlign = android.graphics.Paint.Align.CENTER }
                canvas.drawText(bit, x, y, tp)
            }
        }
        // glowing data motes pulled from the card surface
        for (i in 0 until 12) {
            val seed = i * 1.7f
            val px = sn.cx + (kotlin.math.sin(seed) * sn.width * 0.4f).toFloat()
            val py = sn.cy - rise * (30f + (seed * 23f % 70f)) * d - sn.height * 0.1f
            canvas.drawCircle(px, py, 2.8f * d, CutDraw.fill(0xFFFFFFFF.toInt(), (220 * fade * (1f - (i % 4) * 0.2f)).toInt().coerceIn(0, 220)))
            canvas.drawCircle(px, py, 6f * d, CutDraw.fill(green, (70 * fade).toInt().coerceIn(0, 70)))
        }
        // source glow along the top edge of the card
        val edge = CutDraw.stroke(green, 3f * d)
        edge.alpha = (220 * fade * CutDraw.seg(t, 0f, 0.15f)).toInt().coerceIn(0, 220)
        canvas.drawLine(sn.cx - sn.width / 2f, sn.cy + sn.height / 2f, sn.cx + sn.width / 2f, sn.cy + sn.height / 2f, edge)
    }
}

/** Copy 2: a rubber-stamp slams down on the card with an ink splat and "COPIED" stamp marks. */
private class CloneStamp(a: Activity, s: Snapshot) : SnapshotEffect(800, a, s) {
    private val sn: Snapshot get() = snap!!
    override fun draw(canvas: Canvas, t: Float) {
        val slam = CutDraw.easeIn(CutDraw.seg(t, 0f, 0.22f))
        val bounce = CutDraw.easeOutBack(CutDraw.seg(t, 0.22f, 0.42f))
        val fade = 1f - CutDraw.seg(t, 0.62f, 1f)
        val a = (255 * fade).toInt().coerceIn(0, 255)
        val col = 0xFF9C6BFF.toInt()
        val size = (slam - 0.35f * bounce.coerceAtMost(0f)) // overshoot handled by bounce
        val scale = CutDraw.lerp(2.4f, 1f, CutDraw.easeOut(CutDraw.seg(t, 0f, 0.22f)))
        if (t < 0.22f) {
            // stamp descending from above
            val y = CutDraw.lerp(sn.cy - sn.height * 2.2f, sn.cy - 6f * d, slam)
            drawStamp(canvas, sn.cx, y, 0.72f * scale, col, 200)
        } else {
            // stamp mark on the card, then fading
            val pop = 1f + 0.08f * (1f - CutDraw.seg(t, 0.22f, 0.42f))
            // ink splat behind
            for (i in 0 until 10) {
                val ang = Math.toRadians(i * 36.0 + 12.0)
                val r = (24f + (i % 3) * 12f) * d * pop
                canvas.drawCircle(sn.cx + kotlin.math.cos(ang).toFloat() * r * 2.6f, sn.cy + kotlin.math.sin(ang).toFloat() * r * 1.3f,
                    (3f + (i % 2) * 2f) * d, CutDraw.fill(col, (150 * fade).toInt().coerceIn(0, 150)))
            }
            drawStamp(canvas, sn.cx, sn.cy, 0.72f * pop, col, (210 * fade).toInt().coerceIn(0, 210))
            // impact ring
            val ring = CutDraw.seg(t, 0.22f, 0.55f)
            if (ring < 1f) {
                val r = Math.max(sn.width, sn.height) * (0.35f + ring * 0.45f)
                canvas.drawRoundRect(RectF(sn.cx - r, sn.cy - r * 0.6f, sn.cx + r, sn.cy + r * 0.6f), 20f * d, 20f * d,
                    CutDraw.stroke(col, (4f * (1f - ring)) * d).also { it.alpha = (180 * (1f - ring)).toInt() })
            }
        }
        // little sparkle ticks around the stamp
        if (t > 0.24f) {
            val s = CutDraw.easeOutBack(CutDraw.seg(t, 0.24f, 0.5f))
            for (i in 0 until 4) {
                val ang = Math.toRadians((i * 45.0 + 45.0))
                CutDraw.sparkle(canvas, sn.cx + kotlin.math.cos(ang).toFloat() * sn.width * 0.46f,
                    sn.cy + kotlin.math.sin(ang).toFloat() * sn.height * 0.55f, 9f * d * s, 0xFFFFFFFF.toInt(), (230 * fade).toInt().coerceIn(0, 230))
            }
        }
        // unused var guard
        if (size < -1f) canvas.drawPoint(0f, 0f, CutDraw.fill(col, a))
    }

    private fun drawStamp(canvas: Canvas, cx: Float, cy: Float, s: Float, color: Int, alpha: Int) {
        val w = 120f * d * s
        val h = 58f * d * s
        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(-8f)
        // double border
        canvas.drawRoundRect(RectF(-w / 2f, -h / 2f, w / 2f, h / 2f), 10f * d, 10f * d,
            CutDraw.stroke(color, 4f * d).also { it.alpha = alpha })
        canvas.drawRoundRect(RectF(-w / 2f + 7f * d, -h / 2f + 7f * d, w / 2f - 7f * d, h / 2f - 7f * d), 6f * d, 6f * d,
            CutDraw.stroke(color, 2f * d).also { it.alpha = (alpha * 0.8f).toInt() })
        // "COPIED" text
        val tp = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.alpha = alpha
            textSize = 25f * d * s
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            textAlign = android.graphics.Paint.Align.CENTER
            letterSpacing = 0.12f
        }
        val fm = tp.fontMetrics
        canvas.drawText("COPIED", 0f, -fm.ascent / 2f - fm.descent / 2f, tp)
        canvas.restore()
    }
}
