package hu.zenith.gamebox.game

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

private val YELLOW = hex("#ffff00")
private val RED = hex("#ff0000")
private val WHITE = hex("#ffffff")
private val ORANGE = hex("#ff5f00")
private val LIGHT_GREEN = hex("#55ff55")
private val CYAN = hex("#00ffff")
private val BG1 = hex("#5f00af")
private val BG2 = hex("#00005f")
private val BG3 = hex("#5f0000")

class Bird(o: GameOpts) : TermGame(58, 19) {
    private val best = o.best
    private val body: Int = charColorOf(o, "#ffd23f")
    private val gap = 6
    private val birdX = 10
    private val flapV = -0.5
    private var birdY = 9.0
    private var vel = 0.0
    private var pipeX = 58.0
    private var gapY = 4
    private var flap = false
    private var dist = 0.0

    override fun delay(): Double = 16.0
    override fun start() { started = true; vel = flapV }
    override fun tap(col: Int, side: Int) { flap = true }
    override fun drag(dxCols: Double) { if (abs(dxCols) >= 0.5) flap = true }

    override fun tick() {
        if (!started || over) return
        if (flap) { vel = flapV; flap = false }
        vel = min(0.48, vel + 0.026)
        birdY += vel
        val stepX = min(0.7, 0.28 + score * 0.014)
        pipeX -= stepX; dist += stepX
        if (pipeX < 1) { pipeX = W.toDouble(); gapY = rnd(H - gap - 2) + 2; score += 1.0 }
        if (birdY < 1) { birdY = 1.0; over = true }
        if (birdY > H) { birdY = H.toDouble(); over = true }
        if (!over && birdX + 2 >= pipeX && birdX <= pipeX + 3 && (birdY < gapY || birdY >= gapY + gap)) over = true
    }

    private fun bird(g: Grid, y: Double, up: Boolean) {
        val cx = birdX - 1 + 1.5
        val cy = y + 0.5
        val ink = 0xFF2B1A08.toInt()
        val wing = darker(body, 0.22f)
        val tail = darker(body, 0.4f)
        val beak = 0xFFFF7A1A.toInt()
        // sötét körvonal (teljesen fedő, nem átlátszó)
        g.tri(cx - 1.25, cy - 0.2, cx - 2.3, cy - 0.6, cx - 1.25, cy + 0.42, ink)
        g.ell(cx, cy, 1.62, 0.66, ink)
        g.tri(cx + 1.2, cy - 0.26, cx + 2.3, cy + 0.08, cx + 1.2, cy + 0.42, ink)
        // kitöltés
        g.tri(cx - 1.3, cy - 0.1, cx - 2.1, cy - 0.45, cx - 1.3, cy + 0.3, tail)
        g.ell(cx, cy, 1.5, 0.55, body)
        g.ell(cx - 0.1, cy + 0.22, 0.95, 0.2, lighter(body, 0.45f))
        g.ell(cx - 0.35, cy + (if (up) -0.2 else 0.14), 0.7, 0.22, wing)
        g.tri(cx + 1.25, cy - 0.12, cx + 2.15, cy + 0.08, cx + 1.25, cy + 0.28, beak)
        g.disc(cx + 0.55, cy - 0.18, 0.32, 0xFFFFFFFF.toInt())
        g.disc(cx + 0.65, cy - 0.18, 0.15, 0xFF111111.toInt())
    }

    override fun draw(g: Grid) {
        val s = score
        g.themed("bird", if (s < 20) 0xFF3B8BE8.toInt() else if (s < 40) 0xFF7B4FD0.toInt() else 0xFFC0392B.toInt())
        g.scroll = dist.toFloat()
        if (!started) {
            g.center(birdY, "TAP TO START", WHITE, W)
            bird(g, birdY, false)
            return
        }
        val wall = if (s < 20) 0xFF3FBF4A.toInt() else if (s < 40) 0xFF2FB5C9.toInt() else 0xFFD9453A.toInt()
        if (pipeX >= 1 && pipeX <= W) {
            val x = pipeX - 1
            val topH = (gapY - 1).toDouble()
            if (topH > 0) {
                g.rect(x, 1, 4, topH, wall, 3f, 0f, 1)
                g.rect(x - 0.3, gapY - 1.0, 4.6, 1.0, wall, 5f, 0f, 1)
            }
            val botY = (gapY + gap).toDouble()
            if (botY <= H) {
                g.rect(x, botY, 4, H + 1 - botY, wall, 3f, 0f, 1)
                g.rect(x - 0.3, botY, 4.6, 1.0, wall, 5f, 0f, 1)
            }
        }
        bird(g, birdY, vel < 0)
    }

    override fun hud(): List<Seg> = listOf(
        Seg(" SCORE: ", WHITE),
        Seg(score.toInt().toString(), CYAN),
        Seg("   BEST: ", WHITE),
        Seg(max(best, score.toInt()).toString(), YELLOW),
    )
}
