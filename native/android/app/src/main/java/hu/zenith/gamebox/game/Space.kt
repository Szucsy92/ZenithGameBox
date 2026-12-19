package hu.zenith.gamebox.game

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/** (címke, szín) párok a lövedékekhez. */
val SPACE_BULLETS: List<Pair<String, String>> = listOf(
    "YELLOW" to "#ffff00", "RED" to "#ff0000", "BLUE" to "#00afff", "GREEN" to "#00ff00",
)
val SPACE_SHIPS: List<String> = listOf("╞═❯✦❮═╡", "«═╦╩╦═»", "▄█▀█▀█▄", "╪═▶█◀═╪")

private val START_X = intArrayOf(4, 12, 20, 28, 36, 44)
private val ENEMY = listOf("👾", "🛸", "👽")
private val BG = hex("#0e011c")
private val BORDER = hex("#af87ff")
private val GLOW = hex("#d787ff")
private val WHITE = hex("#e5e5e5")
private val PURPLE = hex("#af87ff")
private val YELLOW = hex("#ffff00")
private val RED = hex("#ff0000")
private val HUD_C = hex("#ffd7ff")
private val BLUE = hex("#00afff")
private val GREEN = hex("#00ff00")

private class Bullet { var a = false; var x = 0.0; var y = 0.0 }

class Space(o: GameOpts) : TermGame(56, 19) {
    private val best = o.best
    private val bulletC: Int = hex(SPACE_BULLETS.firstOrNull { it.first == o.opts["bullet"] }?.second ?: "#ffff00")
    private val bulletLabel: String = SPACE_BULLETS.firstOrNull { hex(it.second) == bulletC }?.first ?: "YELLOW"
    private val ship: String = o.opts["ship"]?.takeIf { it.isNotEmpty() } ?: SPACE_SHIPS[0]

    private var px = 24.0
    private var target = 24.0
    private val bullets = Array(6) { Bullet() }
    private val ex = DoubleArray(18)
    private val ey = DoubleArray(18)
    private val ea = BooleanArray(18)
    private var et = IntArray(18)
    private var dir = 1
    private var espeed = 6
    private var wave = 1
    private var fireTick = 0
    private var pwActive = false
    private var pwX = 0.0
    private var pwY = 0.0
    private var pwType = 2
    private var carrier = -1
    private var mode = 1
    private var pwExpiry = 0.0
    private var fire = false

    init { resetEnemies() }

    private fun resetEnemies() {
        for (i in 0 until 18) {
            ex[i] = START_X[i % 6].toDouble()
            ey[i] = (2 + 2 * (i / 6)).toDouble()
            ea[i] = true
        }
    }

    private fun shoot(x: Double) {
        val b = bullets.firstOrNull { !it.a } ?: return
        b.a = true; b.x = x; b.y = 17.0
    }

    override fun delay(): Double = 15.0

    override fun tap(col: Int, side: Int) {
        target = max(0.0, min(49.0, target + side * 4))
        fire = true
    }

    override fun drag(dxCols: Double) {
        target = max(0.0, min(49.0, target + dxCols))
    }

    override fun tick() {
        if (!started || over) return
        val t = nowSec()
        px += (target - px) * 0.24
        if (fire || fireTick <= 0) {
            fire = false
            fireTick = 15
            if (mode == 1) shoot(px + 3)
            if (mode == 2) { shoot(px + 2); shoot(px + 4) }
            if (mode == 3) { shoot(px + 1); shoot(px + 3); shoot(px + 5) }
        }
        fireTick--
        // erőforrások: powerup + lövedékek
        if (mode > 1 && t >= pwExpiry) mode = 1
        if (pwActive) {
            pwY += 0.14
            if (pwY >= 17.5 && pwX + 1 >= px && pwX <= px + 6) { pwActive = false; mode = pwType; pwExpiry = t + 10 }
            if (pwY > 19) pwActive = false
        }
        for (b in bullets) {
            if (!b.a) continue
            val previousY = b.y
            b.y -= 0.45
            if (b.y < 2) { b.a = false; continue }
            for (i in 0 until 18) {
                val enemyX = ex[i]
                val enemyY = ey[i]
                if (ea[i] && b.y <= enemyY && previousY >= enemyY && b.x >= enemyX - 0.5 && b.x <= enemyX + 2) {
                    ea[i] = false; b.a = false; score = min(99999.0, score + 10)
                    if (i == carrier) { pwActive = true; pwX = enemyX; pwY = b.y; carrier = -1 }
                    break
                }
            }
        }
        // ellenségek
        var shift = false
        for (i in 0 until 18) {
            val x = ex[i]
            if (ea[i] && ((dir == 1 && x >= 53) || (dir == -1 && x <= 0))) shift = true
        }
        if (shift) {
            dir = -dir
            for (i in 0 until 18) {
                ey[i] = ey[i] + 1
                if (ea[i] && ey[i] >= 17) over = true
            }
        } else {
            for (i in 0 until 18) ex[i] = ex[i] + dir.toDouble() / (espeed + 4)
        }
        if (!ea.any { it }) {
            wave++
            val wt = rnd(3)
            resetEnemies(); et = IntArray(18) { wt }
            dir = 1; pwActive = false
            if (wave == 4) carrier = -1
            else { carrier = rnd(18); pwType = if (mode == 1) 2 else 3 }
            if (espeed > 1) espeed--
        }
    }

    private fun drawShip(g: Grid, flick: Double) {
        val v = max(0, SPACE_SHIPS.indexOf(ship))
        val bodyC = intArrayOf(0xFFAF87FF.toInt(), 0xFFFF8A3C.toInt(), 0xFF3FD0C0.toInt(), 0xFF7FE3FF.toInt())[v]
        val wingC = intArrayOf(0xFF7A55D6.toInt(), 0xFFD9601C.toInt(), 0xFF22988A.toInt(), 0xFF4DB0D6.toInt())[v]
        val span = doubleArrayOf(3.5, 3.3, 2.7, 3.0)[v]
        val cx = px + 3.5
        val y0 = 17.25
        g.tri(cx - 0.3, y0 + 1.75, cx, y0 + 1.75 + 0.3 + 0.25 * flick, cx + 0.3, y0 + 1.75, 0xFFFFA23A.toInt())
        g.tri(cx - span, y0 + 1.75, cx - 0.5, y0 + 0.45, cx - 0.5, y0 + 1.75, wingC)
        g.tri(cx + span, y0 + 1.75, cx + 0.5, y0 + 0.45, cx + 0.5, y0 + 1.75, wingC)
        g.rect(cx - 0.55, y0 + 0.05, 1.1, 1.7, bodyC, 8f, 8f, 1)
        g.tri(cx - 0.55, y0 + 0.12, cx, y0 - 0.5, cx + 0.55, y0 + 0.12, bodyC)
        g.ell(cx, y0 + 0.75, 0.26, 0.24, 0xFF9FE8FF.toInt())
    }

    private fun drawEnemy(g: Grid, i: Int, col: Int, t: Double) {
        val x = ex[i]
        val y = ey[i]
        val cx = x + 1.0
        when (et[i]) {
            0 -> {
                g.rect(x + 0.35, y - 0.02, 0.12, 0.22, col, 0f, 0f, 4)
                g.rect(x + 1.53, y - 0.02, 0.12, 0.22, col, 0f, 0f, 4)
                g.rect(x + 0.1, y + 0.15, 1.8, 0.68, col, 7f, 7f, 0)
                g.rect(x + 0.2, y + 0.78, 0.4, 0.22, col, 2f, 0f, 4)
                g.rect(x + 1.4, y + 0.78, 0.4, 0.22, col, 2f, 0f, 4)
                g.disc(x + 0.62, y + 0.45, 0.18, 0xFFFFFFFF.toInt())
                g.disc(x + 1.38, y + 0.45, 0.18, 0xFFFFFFFF.toInt())
                g.disc(x + 0.66, y + 0.47, 0.08, 0xFF111111.toInt())
                g.disc(x + 1.42, y + 0.47, 0.08, 0xFF111111.toInt())
            }
            1 -> {
                g.ell(cx, y + 0.32, 0.55, 0.26, 0xFF9FE8FF.toInt())
                g.ell(cx, y + 0.6, 1.0, 0.24, col, 7f)
                for (k in -1..1) g.disc(cx + k * 0.55, y + 0.62, 0.1, if ((t * 6).toInt() % 3 == k + 1) 0xFFFFFFFF.toInt() else 0xFFFFE03A.toInt())
            }
            else -> {
                g.ell(cx, y + 0.45, 0.85, 0.42, col, 7f)
                g.ell(cx - 0.42, y + 0.45, 0.3, 0.14, 0xFF111111.toInt())
                g.ell(cx + 0.42, y + 0.45, 0.3, 0.14, 0xFF111111.toInt())
            }
        }
    }

    override fun draw(g: Grid) {
        g.themed("space")
        val t = nowSec()
        val flick = 0.5 + 0.5 * kotlin.math.sin(t * 40.0)
        if (!started) {
            g.center(5, "TAP TO START", WHITE, W)
            g.center(7, "DRAG: MOVE (LEFT / RIGHT)", HUD_C, W)
            g.center(9, "TAP: SHOOT  |  CATCH THE DROPPED POWER-UPS", BLUE, W)
            g.center(12, "[ ARSENAL SETUP ]", YELLOW, W)
            g.inner(5, 13, "BULLET: ", WHITE); g.inner(13, 13, bulletLabel, bulletC)
            g.inner(20, 13, " | SHIP:", WHITE)
            drawShip(g, flick)
            return
        }
        if (pwActive) {
            val cx = pwX + 1.0
            val cy = pwY + 0.5
            val pulse = 0.5 + 0.5 * kotlin.math.sin(t * 8.0)
            if (pwType == 2) {
                g.disc(cx, cy, 0.9 + 0.2 * pulse, alphaOf(0xFFFF9A1F.toInt(), 0.3f))
                g.tri(cx - 0.7, cy, cx, cy - 0.5, cx + 0.7, cy, 0xFFFFB347.toInt())
                g.tri(cx - 0.7, cy, cx, cy + 0.5, cx + 0.7, cy, 0xFFE0701A.toInt())
            } else {
                g.disc(cx, cy, 0.9 + 0.2 * pulse, alphaOf(0xFFFFE03A.toInt(), 0.3f))
                g.tri(cx - 0.8, cy + 0.25, cx, cy - 0.6, cx + 0.8, cy + 0.25, 0xFFFFE03A.toInt())
                g.tri(cx - 0.8, cy - 0.15, cx, cy + 0.5, cx + 0.8, cy - 0.15, 0xFFFFC107.toInt())
            }
        }
        val r3 = if (wave % 2 == 1) 0xFF4CE06A.toInt() else 0xFF4CB8FF.toInt()
        for (i in 0 until 18) {
            if (ea[i]) drawEnemy(g, i, if (i < 6) 0xFFB48CFF.toInt() else if (i < 12) 0xFFFFD43B.toInt() else r3, t)
        }
        for (b in bullets) if (b.a) g.rect(b.x + 0.38, b.y, 0.24, 0.85, bulletC, 4f, 8f, 0)
        drawShip(g, flick)
    }

    override fun hud(): List<Seg> {
        val t = nowSec()
        val s = score.toInt()
        val m = if (mode == 1) Seg("NORMAL 🔫", HUD_C)
        else Seg("${if (mode == 2) "DOUBLE" else "TRIPLE"} ${max(0, ceil(pwExpiry - t).toInt())}s", if (mode == 2) YELLOW else RED)
        return listOf(Seg(" 👾  BEST:${max(best, s)} | SCORE:$s | WAVE:$wave | WEAPON:", HUD_C), m)
    }
}
