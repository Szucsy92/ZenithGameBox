package hu.zenith.gamebox.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import hu.zenith.gamebox.game.Memory
import hu.zenith.gamebox.game.lighter
import hu.zenith.gamebox.game.MemoryShapes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

private val CARD_BACK = Color(0xFF6A4BD6)
private val CARD_BACK_LINE = Color(0xFF9378F2)
private val CARD_FACE = Color(0xFFF5F0E6)
private val CARD_FACE_DONE = Color(0xFFDCD3F7)
private val SHAPE_COLORS = listOf(
    Color(0xFFEF4444), Color(0xFFF97316), Color(0xFFEAB308), Color(0xFF22C55E), Color(0xFF14B8A6),
    Color(0xFF3B82F6), Color(0xFF6366F1), Color(0xFFA855F7), Color(0xFFEC4899),
)

private class Geo(val cw: Float, val ch: Float, val gap: Float, val x0: Float, val y0: Float)

/** A lapok elrendezése: a rendelkezésre álló területet kitöltik, a lapok álló téglalapok (legfeljebb 1,45 arány). */
private fun geo(cols: Int, rows: Int, w: Float, h: Float, gap: Float): Geo {
    var cw = (w - gap * (cols + 1)) / cols
    var ch = (h - gap * (rows + 1)) / rows
    val maxRatio = 1.45f
    if (ch > cw * maxRatio) ch = cw * maxRatio
    if (cw > ch * maxRatio) cw = ch * maxRatio
    val tw = cw * cols + gap * (cols - 1)
    val th = ch * rows + gap * (rows - 1)
    return Geo(max(cw, 1f), max(ch, 1f), gap, (w - tw) / 2f, (h - th) / 2f)
}

/** Az alakzatok Path-jai egységkoordinátákban (az első használatkor készülnek). */
private val shapePaths: List<List<Pair<Path, Boolean>>> by lazy {
    MemoryShapes.shapes.map { ops ->
        ops.map { op ->
            val p = Path()
            val d = op.data
            if (op.kind == 0) {
                p.addOval(androidx.compose.ui.geometry.Rect(d[0] - d[2], d[1] - d[2], d[0] + d[2], d[1] + d[2]))
            } else {
                p.moveTo(d[0], d[1])
                var i = 2
                while (i + 1 < d.size) { p.lineTo(d[i], d[i + 1]); i += 2 }
                p.close()
            }
            p to op.cut
        }
    }
}

@Composable
fun MemoryBoard(game: Memory, holder: GridHolder, onCard: (Int, Int) -> Unit, modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier.pointerInput(game) {
            detectTapGestures { p ->
                val g = geo(game.cols, game.rows, size.width.toFloat(), size.height.toFloat(), 8.dp.toPx())
                val c = floor((p.x - g.x0) / (g.cw + g.gap)).toInt()
                val r = floor((p.y - g.y0) / (g.ch + g.gap)).toInt()
                onCard(c, r)
            }
        },
    ) {
        holder.frame.longValue // olvasás: ettől rajzolódik újra
        val g = geo(game.cols, game.rows, size.width, size.height, 8.dp.toPx())
        val strokeThin = 2.dp.toPx()
        val cursorStroke = 3.dp.toPx()
        for (i in 0 until game.cols * game.rows) {
            val c = i % game.cols
            val r = i / game.cols
            val cx = g.x0 + c * (g.cw + g.gap) + g.cw / 2f
            val cy = g.y0 + r * (g.ch + g.gap) + g.ch / 2f
            val p = game.cardFlip(i)
            val sx = max(0.04f, abs(cos(p * PI.toFloat())))
            val w = g.cw * sx
            val radius = min(g.cw, g.ch) * 0.14f
            val left = cx - w / 2f
            val top = cy - g.ch / 2f
            if (p < 0.5f) {
                drawRoundRect(Color(game.backColor), Offset(left, top), Size(w, g.ch), CornerRadius(radius * sx, radius))
                val inset = min(g.cw, g.ch) * 0.1f
                val iw = w - inset * 2f * sx
                if (iw > 2f) {
                    drawRoundRect(
                        Color(lighter(game.backColor, 0.3f)), Offset(cx - iw / 2f, top + inset), Size(iw, g.ch - inset * 2f),
                        CornerRadius(radius * 0.6f * sx, radius * 0.6f), style = Stroke(strokeThin),
                    )
                }
                val dot = min(g.cw, g.ch) * 0.12f
                drawOval(Color(lighter(game.backColor, 0.3f)), Offset(cx - dot * sx, cy - dot), Size(dot * 2f * sx, dot * 2f))
            } else {
                val done = game.cardDone(i)
                val face = if (done) CARD_FACE_DONE else CARD_FACE
                drawRoundRect(face, Offset(left, top), Size(w, g.ch), CornerRadius(radius * sx, radius))
                if (done) {
                    drawRoundRect(
                        Z.Primary, Offset(left, top), Size(w, g.ch), CornerRadius(radius * sx, radius),
                        style = Stroke(strokeThin * 1.5f),
                    )
                }
                drawShape(game.cardShape(i), SHAPE_COLORS[game.cardColor(i) % SHAPE_COLORS.size], face, cx, cy, sx, min(g.cw, g.ch) * 0.34f)
            }
            if (game.started && !game.over && i == game.cursor) {
                val o = 4.dp.toPx()
                drawRoundRect(
                    Color.White, Offset(cx - g.cw / 2f - o, top - o), Size(g.cw + 2 * o, g.ch + 2 * o),
                    CornerRadius(radius + o), style = Stroke(cursorStroke),
                )
            }
        }
    }
}

private fun DrawScope.drawShape(kind: Int, ink: Color, cut: Color, cx: Float, cy: Float, sx: Float, s: Float) {
    val ops = shapePaths[kind]
    withTransform({
        translate(cx, cy)
        scale(s * sx, s, Offset.Zero)
    }) {
        for ((path, isCut) in ops) drawPath(path, if (isCut) cut else ink)
    }
}
