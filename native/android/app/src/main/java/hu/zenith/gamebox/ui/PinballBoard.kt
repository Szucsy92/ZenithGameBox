package hu.zenith.gamebox.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import hu.zenith.gamebox.game.PIN_H
import hu.zenith.gamebox.game.darker
import hu.zenith.gamebox.game.lighter
import hu.zenith.gamebox.game.PIN_W
import hu.zenith.gamebox.game.Pinball
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private val TABLE_BG = Color(0xFF130B30)
private val TABLE_RIM = Color(0xFFFF5FD2)
private val BUMPER_COLORS = listOf(Color(0xFF2BFFFF), Color(0xFFFBD530), Color(0xFF5DFD6D))

private fun Double.f(): Float = this.toFloat()

/** Az asztal belső területe (ív + oldalfalak + indítósáv). */
private val tablePath: Path by lazy {
    val p = Path()
    p.moveTo(12f, 180f)
    val n = 28
    for (i in 1..n) {
        val a = Math.PI + Math.PI * i / n
        p.lineTo((180.0 + 168.0 * cos(a)).toFloat(), (180.0 + 168.0 * sin(a)).toFloat())
    }
    p.lineTo(348f, 690f); p.lineTo(316f, 690f); p.lineTo(316f, 500f)
    p.lineTo(246f, 592f); p.lineTo(246f, 700f); p.lineTo(82f, 700f); p.lineTo(82f, 592f)
    p.lineTo(12f, 500f)
    p.close()
    p
}

@Composable
fun PinballBoard(game: Pinball, holder: GridHolder, onHold: (Int, Boolean) -> Unit, modifier: Modifier = Modifier) {
    val paint = remember {
        android.graphics.Paint().apply {
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD)
        }
    }
    Canvas(
        modifier = modifier.clipToBounds().pointerInput(game) {
            awaitEachGesture {
                val sides = HashMap<Long, Int>()
                val half = size.width / 2f
                val down = awaitFirstDown(requireUnconsumed = false)
                down.consume()
                val s0 = if (down.position.x < half) -1 else 1
                sides[down.id.value] = s0
                onHold(s0, true)
                while (true) {
                    val ev = awaitPointerEvent()
                    for (ch in ev.changes) {
                        val id = ch.id.value
                        if (ch.changedToDownIgnoreConsumed()) {
                            val s = if (ch.position.x < half) -1 else 1
                            sides[id] = s
                            onHold(s, true)
                            ch.consume()
                        } else if (ch.changedToUpIgnoreConsumed()) {
                            val s = sides.remove(id)
                            if (s != null) onHold(s, false)
                            ch.consume()
                        }
                    }
                    if (ev.changes.none { it.pressed }) break
                }
                for (s in sides.values) onHold(s, false)
            }
        },
    ) {
        holder.frame.longValue // olvasás: ettől rajzolódik újra
        val fit = min(size.width / PIN_W.toFloat(), size.height / PIN_H.toFloat())
        // Fekvő (széles) területen közelebbi nézet: a kamera függőlegesen követi a labdát.
        val wide = size.width > size.height
        val sc = if (wide) min(size.width / PIN_W.toFloat(), fit * 2f) else fit
        val ox = (size.width - PIN_W.toFloat() * sc) / 2f
        val oy = if (wide) {
            val want = size.height / 2f - game.by.toFloat() * sc
            max(size.height - PIN_H.toFloat() * sc, min(0f, want))
        } else (size.height - PIN_H.toFloat() * sc) / 2f
        withTransform({
            translate(ox, oy)
            scale(sc, sc, Offset.Zero)
        }) {
            drawTable(game, paint)
        }
    }
}

private fun DrawScope.drawTable(g: Pinball, paint: android.graphics.Paint) {
    // pálya
    drawPath(tablePath, TABLE_BG)
    drawPath(
        tablePath,
        Brush.radialGradient(
            listOf(Color(0x33AD8DFD), Color(0x00AD8DFD)),
            center = Offset(180f, 330f), radius = 260f,
        ),
    )
    // halvány felirat a pálya közepén
    paint.color = 0x14FFFFFF
    paint.textSize = 40f
    drawContext.canvas.nativeCanvas.drawText("ZENITH", 164f, 420f, paint)
    paint.textSize = 18f
    drawContext.canvas.nativeCanvas.drawText("F L I P P E R", 164f, 446f, paint)

    // falak, sling-ek, kapu
    for (s in g.segs) {
        when (s.k) {
            1 -> {
                val fl = g.sflash[if (s.x1 < 150.0) 0 else 1].f()
                val c = Color(0xFFFBD530)
                drawLine(
                    lerpColor(c, Color.White, fl),
                    Offset(s.x1.f(), s.y1.f()), Offset(s.x2.f(), s.y2.f()), 7f + 3f * fl, StrokeCap.Round,
                )
            }
            2 -> drawLine(Color(0xFF5AC8FF), Offset(s.x1.f(), s.y1.f()), Offset(s.x2.f(), s.y2.f()), 3f, StrokeCap.Round)
            else -> drawLine(TABLE_RIM, Offset(s.x1.f(), s.y1.f()), Offset(s.x2.f(), s.y2.f()), 4f, StrokeCap.Round)
        }
    }

    // oszlopok és bumperek
    for (i in g.circs.indices) {
        val c = g.circs[i]
        val cx = c.x.f()
        val cy = c.y.f()
        if (c.k == 1) {
            val col = BUMPER_COLORS[i % BUMPER_COLORS.size]
            val fl = g.flash[i].f()
            val lit = g.lamps[i]
            val r = c.r.f() * (1f + 0.12f * fl)
            drawCircle(col.copy(alpha = 0.10f + 0.25f * fl), r + 10f, Offset(cx, cy))
            drawCircle(Color(0xFF0B0720), r, Offset(cx, cy))
            drawCircle(col.copy(alpha = (if (lit) 0.45f else 0.16f) + 0.5f * fl), r - 4f, Offset(cx, cy))
            drawCircle(lerpColor(col, Color.White, fl), r, Offset(cx, cy), style = Stroke(4f))
            drawCircle(lerpColor(col, Color.White, 0.6f), 5f, Offset(cx, cy))
        } else {
            drawCircle(Color(0xFF8C86A6), c.r.f(), Offset(cx, cy))
            drawCircle(Color(0xFFE6E0FF), c.r.f(), Offset(cx, cy), style = Stroke(2f))
        }
    }

    // indító: rúgó és dugattyú
    val pull = g.charge.f() * 22f
    val headY = 662f + pull
    val spring = Path()
    spring.moveTo(332f, headY)
    var k = 0
    var yy = headY + 4f
    while (yy < 690f) {
        spring.lineTo(if (k % 2 == 0) 324f else 340f, yy)
        yy += 5f; k++
    }
    spring.lineTo(332f, 690f)
    drawPath(spring, Color(0xFFB8B2D0), style = Stroke(2f))
    drawRect(Color(0xFFE6E0FF), Offset(322f, headY - 4f), Size(20f, 6f))

    // flipperek
    for (f in 0..1) {
        val px = if (f == 0) 82f else 246f
        val py = 592f
        val sg = if (f == 0) 1f else -1f
        val a = g.th[f].f()
        val dx = sg * cos(a)
        val dy = sin(a)
        val tx = px + dx * 70f
        val ty = py + dy * 70f
        val nx = -dy
        val ny = dx
        val body = Path()
        body.moveTo(px + nx * 9f, py + ny * 9f)
        body.lineTo(tx + nx * 5f, ty + ny * 5f)
        body.lineTo(tx - nx * 5f, ty - ny * 5f)
        body.lineTo(px - nx * 9f, py - ny * 9f)
        body.close()
        val col = if (g.held[f]) Color.White else Color(0xFFD9CCFF)
        drawPath(body, col)
        drawCircle(col, 9f, Offset(px, py))
        drawCircle(col, 5f, Offset(tx, ty))
        drawCircle(Color(0xFF7A5BE0), 3.5f, Offset(px, py))
    }

    // labda
    if (g.state != 2) {
        val bx = g.bx.f()
        val by = g.by.f()
        drawCircle(Color(0x55000000), 10f, Offset(bx + 3f, by + 4f))
        drawCircle(
            Brush.radialGradient(
                listOf(Color(lighter(g.ballColor, 0.75f)), Color(g.ballColor), Color(darker(g.ballColor, 0.6f))),
                center = Offset(bx - 3.5f, by - 3.5f), radius = 13f,
            ),
            10f, Offset(bx, by),
        )
    }

    // indítás: erősségcsík
    if (g.state == 0 && g.started && !g.over) {
        val bw = 110f
        val bx0 = 164f - bw / 2f
        drawRect(Color(0xFF211B30), Offset(bx0, 672f), Size(bw, 9f))
        drawRect(lerpColor(Color(0xFF5DFD6D), Color(0xFFFF5F5F), g.charge.f()), Offset(bx0, 672f), Size(bw * g.charge.f(), 9f))
        drawRect(Color(0xFFAD8DFD), Offset(bx0, 672f), Size(bw, 9f), style = Stroke(1.5f))
        if (g.charge <= 0.0) {
            paint.color = 0xCCF4EFFE.toInt()
            paint.textSize = 12f
            drawContext.canvas.nativeCanvas.drawText("TARTSD LENYOMVA AZ INDÍTÁSHOZ", 164f, 666f, paint)
        }
    }

    // üzenet
    if (g.msgT > 0.0 && g.msg.isNotEmpty()) {
        val al = min(1.0, g.msgT * 2.0).f()
        paint.color = android.graphics.Color.argb((255 * al).toInt(), 255, 215, 255)
        paint.textSize = 26f
        drawContext.canvas.nativeCanvas.drawText(g.msg, 164f, 380f, paint)
    }
}

private fun lerpColor(a: Color, b: Color, t: Float): Color {
    val k = max(0f, min(1f, t))
    return Color(
        a.red + (b.red - a.red) * k, a.green + (b.green - a.green) * k,
        a.blue + (b.blue - a.blue) * k, a.alpha + (b.alpha - a.alpha) * k,
    )
}
