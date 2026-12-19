package hu.zenith.gamebox.game

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

private val WHITE = hex("#ffffff")
private val BLACK = hex("#000000")
private val BG = hex("#eeeeee")
private val BORDER = hex("#585858")
private val CLOUD = hex("#bcbcbc")
private val GROUND_C = hex("#808080")
private val CACTUS = hex("#00aa00")
private val DINO_A = hex("#af87ff")
private val DINO_B = hex("#af5fff")

class Dino(o: GameOpts) : TermGame(58, 19) {
    private val best = o.best
    private val ground = 19 - 2
    private val skin: Int = charColorOf(o, "#6bd96b")
    private val dinoX = 8
    private val jumpV = -0.65
    private val maxFall = 0.6
    private val clouds = listOf(intArrayOf(4, 1), intArrayOf(27, 5), intArrayOf(50, 3))
    private var dinoY = ground.toDouble()
    private var vel = 0.0
    private var cactusX = 58.0
    private var cactusH = 3
    private var speed = 0.4
    private var jump = false
    private var dist = 0.0

    override fun delay(): Double = 16.0
    override fun start() { started = true; vel = jumpV }
    override fun tap(col: Int, side: Int) { jump = true }
    override fun drag(dxCols: Double) { if (abs(dxCols) >= 0.5) jump = true }

    override fun tick() {
        if (!started || over) return
        if (jump) { if (dinoY >= ground) vel = jumpV; jump = false }
        vel = min(maxFall, vel + 0.026)
        dinoY = min(ground.toDouble(), dinoY + vel)
        cactusX -= speed
        dist += speed
        if (cactusX < -3) {
            cactusX = W.toDouble(); cactusH = rnd(2) + 2; score += 1.0
            if (score.toInt() % 5 == 0) speed = min(0.9, speed + 0.075)
        }
        if (dinoX + 4 >= cactusX && dinoX <= cactusX + 2 && dinoY >= ground - cactusH + 1) over = true
    }

    private fun wrap(v: Double, m: Double): Double = ((v % m) + m) % m

    private fun dino(g: Grid) {
        val x0 = (dinoX - 1).toDouble()
        val y0 = dinoY - 1
        val body = skin
        val dark = darker(skin, 0.35f)
        val air = dinoY < ground
        val phase = (System.nanoTime() / 90_000_000L) % 2L == 0L
        val h1 = if (air || phase) 0.55 else 0.3
        val h2 = if (air || !phase) 0.55 else 0.3
        g.rect(x0 + 1.25, y0 + 2.0 - h1, 0.62, h1, dark, 3f, 0f, 4)
        g.rect(x0 + 2.45, y0 + 2.0 - h2, 0.62, h2, dark, 3f, 0f, 4)
        g.tri(x0 + 0.0, y0 + 0.95, x0 + 1.3, y0 + 0.55, x0 + 1.3, y0 + 1.35, dark)
        g.rect(x0 + 0.9, y0 + 0.5, 2.6, 1.1, body, 10f, 0f, 0)
        g.rect(x0 + 1.2, y0 + 1.18, 2.0, 0.28, lighter(skin, 0.5f), 4f, 0f, 4)
        g.rect(x0 + 2.9, y0 + 0.0, 2.05, 0.9, body, 9f, 0f, 0)
        for (i in 0..2) g.tri(x0 + 1.1 + i * 0.7, y0 + 0.55, x0 + 1.4 + i * 0.7, y0 + 0.15, x0 + 1.7 + i * 0.7, y0 + 0.55, dark)
        g.disc(x0 + 4.1, y0 + 0.3, 0.22, 0xFFFFFFFF.toInt())
        g.disc(x0 + 4.2, y0 + 0.3, 0.1, 0xFF111111.toInt())
        g.rect(x0 + 3.9, y0 + 0.62, 0.95, 0.08, dark, 0f, 0f, 4)
    }

    override fun draw(g: Grid) {
        g.themed("dino")
        g.scroll = dist.toFloat()
        // talaj
        g.rect(0, ground + 1, W, H - ground, 0xFFD9A35F.toInt(), 0f, 0f, 4)
        g.rect(0, ground + 1, W, 0.2, 0xFF8A5A2B.toInt(), 0f, 0f, 4)
        for (i in 0 until 16) {
            val x = wrap(i * 3.7 - dist, W.toDouble())
            g.rect(x, ground + 1.55 + (i % 3) * 0.3, 0.5 + (i % 3) * 0.25, 0.14, 0xFFB5834A.toInt(), 2f, 0f, 4)
        }
        if (!started) {
            g.center(H / 2, " TAP TO START ", 0xFF4A230C.toInt(), W)
            dino(g)
            return
        }
        if (cactusX >= 1 && cactusX <= W - 3) {
            val x0 = cactusX - 1
            val hh = cactusH.toDouble()
            val top = (ground - cactusH + 1).toDouble()
            val c = 0xFF3FA24F.toInt()
            g.rect(x0 + 1.0, top, 1.0, hh, c, 7f, 0f, 1)
            g.rect(x0 + 0.1, top + hh * 0.42, 1.0, 0.45, c, 5f, 0f, 1)
            g.rect(x0 + 0.1, top + hh * 0.12, 0.45, hh * 0.5, c, 5f, 0f, 1)
            g.rect(x0 + 1.95, top + hh * 0.55, 1.0, 0.45, c, 5f, 0f, 1)
            g.rect(x0 + 2.5, top + hh * 0.25, 0.45, hh * 0.55, c, 5f, 0f, 1)
        }
        dino(g)
    }

    override fun hud(): List<Seg> {
        val r = Math.round(speed / 0.4 * 10) / 10.0
        val rs = if (r == Math.floor(r)) r.toInt().toString() else r.toString()
        return listOf(Seg(" HI: ${max(best, score.toInt())} | SCORE: ${score.toInt()} | SPEED: $rs ", WHITE))
    }
}
