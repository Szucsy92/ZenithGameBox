package hu.zenith.gamebox.ui

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import hu.zenith.gamebox.game.CH
import hu.zenith.gamebox.game.CW
import hu.zenith.gamebox.game.Grid
import hu.zenith.gamebox.game.Shape
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Játékonkénti témák: animált háttér, domború vektoros sprite-ok, keret és vignetta. */
object Themes {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rf = RectF()
    private val path = Path()
    private val clip = Path()

    private fun wrap(v: Float, m: Float): Float = ((v % m) + m) % m

    fun argb(a: Float, c: Int): Int = ((255 * a.coerceIn(0f, 1f)).toInt() shl 24) or (c and 0x00ffffff)

    fun mix(c: Int, target: Int, f: Float): Int {
        val k = f.coerceIn(0f, 1f)
        val r = ((c shr 16 and 255) + ((target shr 16 and 255) - (c shr 16 and 255)) * k).toInt()
        val g = ((c shr 8 and 255) + ((target shr 8 and 255) - (c shr 8 and 255)) * k).toInt()
        val b = ((c and 255) + ((target and 255) - (c and 255)) * k).toInt()
        return (c and (0xff shl 24)) or (r shl 16) or (g shl 8) or b
    }

    private fun lighten(c: Int, f: Float) = mix(c, 0xFFFFFFFF.toInt(), f)
    private fun darken(c: Int, f: Float) = mix(c, 0xFF000000.toInt(), f)

    private fun borderColor(theme: String): Int = when (theme) {
        "bird" -> 0xFFFFC857
        "dino" -> 0xFFE59A4B
        "pong" -> 0xFFFF4FD8
        "space" -> 0xFFAF87FF
        "jump" -> 0xFF7FD1FF
        "snake" -> 0xFF55FF55
        else -> 0xFFAF87FF
    }.toInt()

    private fun vgrad(c: Canvas, l: Float, t: Float, r: Float, b: Float, top: Int, bot: Int) {
        p.shader = LinearGradient(0f, t, 0f, b, top, bot, Shader.TileMode.CLAMP)
        c.drawRect(l, t, r, b, p)
        p.shader = null
    }

    private fun glowDisc(c: Canvas, cx: Float, cy: Float, r: Float, color: Int, a: Float) {
        p.shader = RadialGradient(cx, cy, r, intArrayOf(argb(a, color), argb(0f, color)), null, Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, r, p)
        p.shader = null
    }

    private fun cloud(c: Canvas, cx: Float, cy: Float, s: Float, a: Float, color: Int = 0xFFFFFFFF.toInt()) {
        p.color = argb(a, color)
        rf.set(cx - 34 * s, cy - 6 * s, cx + 34 * s, cy + 12 * s); c.drawOval(rf, p)
        rf.set(cx - 20 * s, cy - 18 * s, cx + 8 * s, cy + 8 * s); c.drawOval(rf, p)
        rf.set(cx - 4 * s, cy - 24 * s, cx + 24 * s, cy + 6 * s); c.drawOval(rf, p)
    }

    private fun star(c: Canvas, x: Float, y: Float, r: Float, a: Float) {
        p.color = argb(a, 0xFFFFFFFF.toInt())
        c.drawCircle(x, y, r, p)
    }

    // ------------------------------------------------------------------------------------------
    // háttér
    // ------------------------------------------------------------------------------------------
    fun backdrop(c: Canvas, g: Grid, t: Float) {
        val fw = g.cols * CW.toFloat()
        val fh = g.rows * CH.toFloat()
        p.color = 0xFF060310.toInt()
        c.drawRect(0f, 0f, fw, fh, p)
        val l = CW.toFloat()
        val tp = CH.toFloat()
        val r = (g.cols - 1) * CW.toFloat()
        val b = (g.rows - 1) * CH.toFloat()
        val w = r - l
        val h = b - tp
        clip.reset()
        rf.set(l, tp, r, b)
        clip.addRoundRect(rf, 14f, 14f, Path.Direction.CW)
        c.save()
        c.clipPath(clip)
        val sc = g.scroll
        when (g.theme) {
            "bird" -> {
                val top = if (g.tint != 0) g.tint else 0xFF3B8BE8.toInt()
                vgrad(c, l, tp, r, b, top, lighten(top, 0.62f))
                glowDisc(c, l + w * 0.82f, tp + h * 0.2f, h * 0.3f, 0xFFFFF3B0.toInt(), 0.55f)
                p.color = 0xFFFFF6C8.toInt(); c.drawCircle(l + w * 0.82f, tp + h * 0.2f, h * 0.07f, p)
                for (i in 0 until 5) {
                    val sp = 0.35f + 0.18f * (i % 3)
                    val cx = l + wrap(i * w * 0.31f - sc * CW * sp + 40f, w + 160f) - 80f
                    cloud(c, cx, tp + h * (0.10f + 0.13f * (i % 3)) + 6f * sin(t * 0.6f + i), 0.8f + 0.25f * (i % 3), 0.85f)
                }
                for (layer in 0..1) {
                    path.reset()
                    path.moveTo(l, b)
                    var x = 0f
                    while (x <= w + 12f) {
                        val yy = b - h * (0.09f + 0.05f * layer) - sin((x + sc * CW * (0.3f + 0.2f * layer)) / (60f + 45f * layer)) * h * 0.035f
                        path.lineTo(l + x, yy)
                        x += 12f
                    }
                    path.lineTo(r, b); path.close()
                    p.color = if (layer == 0) 0xFF3FA55A.toInt() else 0xFF2D8A48.toInt()
                    c.drawPath(path, p)
                }
            }
            "dino" -> {
                vgrad(c, l, tp, r, b, 0xFFFF8F5A.toInt(), 0xFFFFE6B5.toInt())
                glowDisc(c, l + w * 0.7f, tp + h * 0.5f, h * 0.42f, 0xFFFF6A3A.toInt(), 0.5f)
                p.color = 0xFFFF5B2E.toInt(); c.drawCircle(l + w * 0.7f, tp + h * 0.5f, h * 0.17f, p)
                for (layer in 0..1) {
                    path.reset()
                    path.moveTo(l, b)
                    var x = 0f
                    val per = 150f + 90f * layer
                    while (x <= w + 20f) {
                        val ph = wrap(x + sc * CW * (0.12f + 0.12f * layer), per) / per
                        val tri = 1f - abs(ph * 2f - 1f)
                        path.lineTo(l + x, b - h * (0.22f + 0.05f * layer) - tri * h * (0.18f - 0.05f * layer))
                        x += 20f
                    }
                    path.lineTo(r, b); path.close()
                    p.color = argb(0.55f + 0.15f * layer, if (layer == 0) 0xFFD9805A.toInt() else 0xFFB8654D.toInt())
                    c.drawPath(path, p)
                }
                for (i in 0 until 3) {
                    val cx = l + wrap(i * w * 0.4f - sc * CW * 0.15f, w + 160f) - 80f
                    cloud(c, cx, tp + h * (0.1f + 0.1f * i), 0.9f, 0.55f, 0xFFFFF1DD.toInt())
                }
            }
            "pong" -> {
                val hy = tp + h * 0.62f
                vgrad(c, l, tp, r, hy, 0xFF10002A.toInt(), 0xFF3A0A66.toInt())
                vgrad(c, l, hy, r, b, 0xFF2B0850.toInt(), 0xFF10002A.toInt())
                for (i in 0 until 26) star(c, l + ((i * 53) % 100) / 100f * w, tp + ((i * 31) % 62) / 100f * h, 1f + (i % 3) * 0.5f, 0.4f + 0.4f * abs(sin(t + i)))
                c.save(); c.clipRect(l, tp, r, hy)
                p.shader = LinearGradient(0f, hy - h * 0.2f, 0f, hy, 0xFFFF3EA5.toInt(), 0xFFFFB347.toInt(), Shader.TileMode.CLAMP)
                c.drawCircle(l + w / 2, hy, h * 0.2f, p)
                p.shader = null
                c.restore()
                p.style = Paint.Style.STROKE
                p.strokeWidth = 1.6f
                p.color = argb(0.55f, 0xFFFF4FD8.toInt())
                for (k in -9..9) c.drawLine(l + w / 2 + k * w * 0.05f, hy, l + w / 2 + k * w * 0.3f, b, p)
                for (j in 0..8) {
                    val z = (j + (t * 0.5f) % 1f) / 9f
                    val y = hy + (b - hy) * z * z
                    c.drawLine(l, y, r, y, p)
                }
                p.color = argb(0.9f, 0xFFFF9BEA.toInt())
                c.drawLine(l, hy, r, hy, p)
                p.style = Paint.Style.FILL
            }
            "space" -> {
                vgrad(c, l, tp, r, b, 0xFF04010C.toInt(), 0xFF170636.toInt())
                glowDisc(c, l + w * 0.2f, tp + h * 0.3f, w * 0.5f, 0xFF4A1FB0.toInt(), 0.35f)
                glowDisc(c, l + w * 0.85f, tp + h * 0.7f, w * 0.5f, 0xFF1F5FB0.toInt(), 0.3f)
                for (i in 0 until 70) {
                    val x = l + ((i * 73) % 100) / 100f * w
                    val base = ((i * 37) % 100) / 100f * h
                    val sp = 6f + (i % 5) * 9f
                    val y = tp + wrap(base + t * sp, h)
                    star(c, x, y, 0.7f + (i % 3) * 0.5f, 0.35f + 0.55f * abs(sin(t * 1.5f + i)))
                }
            }
            "jump" -> {
                vgrad(c, l, tp, r, b, 0xFF58B8FF.toInt(), 0xFFE0F7FF.toInt())
                for (i in 0 until 6) {
                    val cx = l + wrap(((i * 47) % 100) / 100f * w + t * (6f + i * 2f), w + 140f) - 70f
                    val cy = tp + wrap(((i * 29) % 100) / 100f * h + sc * CH * 0.35f, h + 60f) - 30f
                    cloud(c, cx, cy, 0.7f + 0.2f * (i % 3), 0.8f)
                }
            }
            "snake" -> {
                vgrad(c, l, tp, r, b, 0xFF0A2412.toInt(), 0xFF071A0D.toInt())
                val tw = 2f * CW
                val th = CH.toFloat()
                p.color = 0xFF0F3319.toInt()
                var ty = 0
                while (tp + ty * th < b) {
                    var tx = 0
                    while (l + tx * tw < r) {
                        if ((tx + ty) % 2 == 0) c.drawRect(l + tx * tw, tp + ty * th, l + (tx + 1) * tw, tp + (ty + 1) * th, p)
                        tx++
                    }
                    ty++
                }
            }
            else -> vgrad(c, l, tp, r, b, 0xFF1A0233.toInt(), 0xFF0E011C.toInt())
        }
        c.restore()
    }

    /** Vignetta és keret a rács (és a sprite-ok) fölött. */
    fun finish(c: Canvas, g: Grid) {
        val l = CW.toFloat()
        val tp = CH.toFloat()
        val r = (g.cols - 1) * CW.toFloat()
        val b = (g.rows - 1) * CH.toFloat()
        val w = r - l
        val h = b - tp
        c.save()
        clip.reset(); rf.set(l, tp, r, b); clip.addRoundRect(rf, 14f, 14f, Path.Direction.CW)
        c.clipPath(clip)
        p.shader = RadialGradient(l + w / 2, tp + h / 2, max(w, h) * 0.7f, intArrayOf(0x00000000, 0x00000000, 0x66000000), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(l, tp, r, b, p)
        p.shader = null
        c.restore()
        val bc = borderColor(g.theme)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 9f; p.color = argb(0.12f, bc); rf.set(l - 2, tp - 2, r + 2, b + 2); c.drawRoundRect(rf, 16f, 16f, p)
        p.strokeWidth = 3.5f; p.color = bc; rf.set(l, tp, r, b); c.drawRoundRect(rf, 14f, 14f, p)
        p.style = Paint.Style.FILL
    }

    // ------------------------------------------------------------------------------------------
    // sprite-ok
    // ------------------------------------------------------------------------------------------
    fun shapes(c: Canvas, g: Grid) {
        val w = CW.toFloat()
        val h = CH.toFloat()
        c.save()
        c.clipRect(w, h, (g.cols - 1) * w, (g.rows - 1) * h)
        for (s in g.shapes) {
            val f = s.f
            when (s.kind) {
                0, 1, 4 -> {
                    val x = (f[0] + 1f) * w
                    val y = f[1] * h
                    val ww = f[2] * w
                    val hh = f[3] * h
                    val rad = f[4]
                    if (s.glow > 0f) for (i in 1..3) {
                        val e = s.glow * i / 3f
                        rf.set(x - e, y - e, x + ww + e, y + hh + e)
                        p.color = argb(0.10f, s.color)
                        c.drawRoundRect(rf, rad + e, rad + e, p)
                    }
                    rf.set(x, y, x + ww, y + hh)
                    if (s.kind == 0) {
                        p.shader = LinearGradient(0f, y, 0f, y + hh, lighten(s.color, 0.3f), darken(s.color, 0.28f), Shader.TileMode.CLAMP)
                    } else if (s.kind == 1) {
                        p.shader = LinearGradient(x, 0f, x + ww, 0f, intArrayOf(darken(s.color, 0.3f), lighten(s.color, 0.25f), darken(s.color, 0.38f)), floatArrayOf(0f, 0.35f, 1f), Shader.TileMode.CLAMP)
                    } else p.color = s.color
                    c.drawRoundRect(rf, rad, rad, p)
                    p.shader = null
                }
                2 -> {
                    val cx = (f[0] + 1f) * w
                    val cy = f[1] * h
                    val rx = f[2] * w
                    val ry = f[3] * h
                    if (s.glow > 0f) for (i in 1..3) {
                        val e = s.glow * i / 3f
                        rf.set(cx - rx - e, cy - ry - e, cx + rx + e, cy + ry + e)
                        p.color = argb(0.12f, s.color)
                        c.drawOval(rf, p)
                    }
                    rf.set(cx - rx, cy - ry, cx + rx, cy + ry)
                    p.shader = RadialGradient(cx - rx * 0.3f, cy - ry * 0.4f, max(rx, ry) * 1.5f, lighten(s.color, 0.45f), darken(s.color, 0.25f), Shader.TileMode.CLAMP)
                    c.drawOval(rf, p)
                    p.shader = null
                }
                3 -> {
                    path.reset()
                    path.moveTo((f[0] + 1f) * w, f[1] * h)
                    path.lineTo((f[2] + 1f) * w, f[3] * h)
                    path.lineTo((f[4] + 1f) * w, f[5] * h)
                    path.close()
                    p.color = s.color
                    c.drawPath(path, p)
                }
            }
        }
        c.restore()
    }
}
