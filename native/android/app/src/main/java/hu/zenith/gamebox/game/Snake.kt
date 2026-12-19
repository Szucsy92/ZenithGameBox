package hu.zenith.gamebox.game

import kotlin.math.floor
import kotlin.math.max

private val BG = hex("#06140a")
private val GRID = hex("#0f2a16")
private val BORDER = hex("#55ff55")
private val HEAD = hex("#aaffaa")
private val BODY = hex("#33dd55")
private val FOOD = hex("#ff3355")
private val HUD_C = hex("#ccffcc")
private val WHITE = hex("#ffffff")

private class Pt(val x: Int, val y: Int)

class Snake(o: GameOpts) : TermGame(29 * 2, 19) {
    private val best = o.best
    private val skin: Int = charColorOf(o, "#2fd65a")
    private val vibrate = o.vibrate
    private val gw = 29
    private val gh = 19
    private val body = ArrayList<Pt>().apply { add(Pt(14, 10)); add(Pt(13, 10)); add(Pt(12, 10)) }
    private var dx = 1
    private var dy = 0
    private var nextDx = 1
    private var nextDy = 0
    private var food = Pt(20, 10)

    private fun place() {
        do {
            food = Pt(rnd(gw) + 1, rnd(gh) + 1)
        } while (body.any { it.x == food.x && it.y == food.y })
    }

    private fun turn(nx: Int, ny: Int) {
        if (nx != -dx || ny != -dy) { nextDx = nx; nextDy = ny }
    }

    override fun delay(): Double = max(70.0, 160.0 - score * 4)

    override fun dir(dx: Int, dy: Int) { turn(dx, dy) }

    override fun tick() {
        if (!started || over) return
        dx = nextDx; dy = nextDy
        val head = body[0]
        val h = Pt(head.x + dx, head.y + dy)
        if (h.x < 1 || h.x > gw || h.y < 1 || h.y > gh || body.any { it.x == h.x && it.y == h.y }) {
            over = true
            vibrate(120L)
            return
        }
        body.add(0, h)
        if (h.x == food.x && h.y == food.y) { score += 1.0; place() } else body.removeAt(body.size - 1)
    }

    override fun draw(g: Grid) {
        g.themed("snake")
        val t = System.nanoTime() / 1_000_000_000.0
        // alma
        val fx = (food.x - 1) * 2 + 1.0
        val fy = food.y + 0.5
        val pulse = 0.88 + 0.12 * kotlin.math.sin(t * 6.0)
        g.disc(fx, fy, 0.78 * pulse, 0xFFFF3355.toInt(), 8f)
        g.disc(fx - 0.25, fy - 0.2, 0.16, 0xAAFFFFFF.toInt())
        g.rect(fx - 0.06, food.y + 0.02, 0.12, 0.22, 0xFF6B3A1E.toInt(), 1f, 0f, 4)
        g.ell(fx + 0.3, food.y + 0.14, 0.3, 0.1, 0xFF4CD964.toInt())
        // kígyó: összekötött, lekerekített szakaszok
        for (i in body.indices.reversed()) {
            val p = body[i]
            val x = (p.x - 1) * 2.0
            val c = if (i == 0) lighter(skin, 0.45f) else if (i % 2 == 0) skin else darker(skin, 0.14f)
            if (i + 1 < body.size) {
                val q = body[i + 1]
                val bx = minOf(p.x, q.x).toDouble()
                val by = minOf(p.y, q.y).toDouble()
                val horiz = p.y == q.y
                if (horiz) g.rect((bx - 1) * 2 + 0.2, p.y + 0.12, 3.6, 0.76, c, 6f, 0f, 0)
                else g.rect(x + 0.2, by + 0.12, 1.6, 1.76, c, 6f, 0f, 0)
            }
            g.rect(x + 0.06, p.y + 0.06, 1.88, 0.88, c, 9f, if (i == 0) 8f else 0f, 0)
        }
        val hd = body[0]
        val hx = (hd.x - 1) * 2 + 1.0
        val hy = hd.y + 0.5
        val ex1 = if (dx != 0) 0.25 * dx else 0.0
        val ey1 = if (dy != 0) 0.2 * dy else 0.0
        val sx = if (dy != 0) 0.45 else 0.0
        val sy = if (dx != 0) 0.2 else 0.0
        for (k in -1..1 step 2) {
            g.disc(hx + ex1 + k * sx, hy + ey1 + k * sy, 0.26, 0xFFFFFFFF.toInt())
            g.disc(hx + ex1 * 1.8 + k * sx, hy + ey1 * 1.8 + k * sy, 0.12, 0xFF111111.toInt())
        }
        if (!started) {
            g.center(5, "TAP TO START", WHITE, gw * 2)
            g.center(7, "JOYSTICK: IRÁNY", HUD_C, gw * 2)
        }
    }

    override fun hud(): List<Seg> =
        listOf(Seg(" SCORE: ${score.toInt()}   BEST: ${max(best, score.toInt())}", HUD_C))
}
