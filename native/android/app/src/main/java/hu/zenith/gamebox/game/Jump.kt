package hu.zenith.gamebox.game

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

val JUMP_SKINS: List<String> = listOf("#00ff00", "#ff5f00", "#ffff00", "#af5fff")

private val BG = hex("#262626")
private val BORDER = hex("#af87ff")
private val GLOW = hex("#d787ff")
private val HUD_C = hex("#ffd7ff")
private val WHITE = hex("#e5e5e5")
private val CYAN = hex("#00afff")
private val YELLOW = hex("#ffff00")
private val GREEN = hex("#00ff00")
private val PURPLE = hex("#af5fff")

private class Plat(var x: Double, var y: Double, var a: Boolean, var d: Int, var max: Int, var b: Int)

class Jump(o: GameOpts) : TermGame(58, 19) {
    private val best = o.best
    private val jp = -0.65
    private val maxFall = 0.65
    private val yellowProb = 6
    private val purpleProb = 15
    private val player: Int = hex(JUMP_SKINS.getOrNull((o.opts["skin"]?.toIntOrNull() ?: 1) - 1) ?: "#00ff00")

    private var px = floor(58 / 2.0)
    private var py = (19 - 3).toDouble()
    private var vy = jp
    private var target = px
    private var groundY = (19 - 1).toDouble()
    private var ground = true
    private val pl = listOf(
        Plat(6.0, 14.0, true, 1, -1, -1),
        Plat(22.0, 10.0, true, -1, -1, -1),
        Plat(38.0, 6.0, true, 1, -1, -1),
        Plat(18.0, 2.0, true, 0, -1, -1),
    )

    override fun delay(): Double = 16.0

    override fun tap(col: Int, side: Int) {
        target = max(3.0, min((W - 3).toDouble(), col.toDouble()))
    }

    override fun drag(dxCols: Double) {
        target = max(3.0, min((W - 3).toDouble(), target + dxCols))
    }

    override fun tick() {
        if (!started || over) return
        px += (target - px) * 0.16
        vy = min(maxFall, vy + 0.026)
        py += vy
        if (vy > 0) {
            if (ground && py >= groundY) {
                py = groundY; vy = jp
            } else {
                for (p in pl) {
                    if (p.a && py >= p.y && py - vy <= p.y && px + 1 >= p.x && px - 3 <= p.x + 9) {
                        py = p.y
                        if (p.max == -2) vy = jp * 3
                        else {
                            vy = jp
                            if (p.max != -1) { p.b--; if (p.b <= 0) p.a = false }
                        }
                        break
                    }
                }
            }
        }
        for (p in pl) {
            if (p.a && p.d != 0) {
                p.x += p.d * 0.09
                if (p.x < 2) { p.x = 2.0; p.d = 1 }
                if (p.x > W - 11) { p.x = (W - 11).toDouble(); p.d = -1 }
            }
        }
        if (py < 7) {
            val shift = 7 - py
            py = 7.0; score += shift
            if (ground) { groundY += shift; if (groundY > H) ground = false }
            for (p in pl) {
                p.y += shift
                if (p.y > H - 1) {
                    p.y -= 16; p.x = (rnd(W - 12) + 2).toDouble(); p.a = true; p.d = rnd(3) - 1
                    if (rnd(purpleProb) == 0) { p.max = -2; p.b = -1 }
                    else if (rnd(yellowProb) == 0) { p.max = 2; p.b = 2 }
                    else { p.max = -1; p.b = -1 }
                }
            }
        }
        if (py > H) over = true
    }

    private fun hero(g: Grid, y0: Double) {
        val x0 = px - 3
        val dark = alphaOf(0xFF000000.toInt(), 0.35f)
        g.rect(x0 + 0.9, y0 + 1.62, 1.0, 0.38, 0xFF3A2A66.toInt(), 4f, 0f, 4)
        g.rect(x0 + 3.1, y0 + 1.62, 1.0, 0.38, 0xFF3A2A66.toInt(), 4f, 0f, 4)
        g.rect(x0 + 0.4, y0 + 0.15, 4.2, 1.55, player, 12f, 8f, 0)
        g.rect(x0 + 0.9, y0 + 1.35, 3.2, 0.3, dark, 4f, 0f, 4)
        g.disc(x0 + 1.75, y0 + 0.72, 0.34, 0xFFFFFFFF.toInt())
        g.disc(x0 + 3.25, y0 + 0.72, 0.34, 0xFFFFFFFF.toInt())
        g.disc(x0 + 1.9, y0 + 0.74, 0.15, 0xFF111111.toInt())
        g.disc(x0 + 3.4, y0 + 0.74, 0.15, 0xFF111111.toInt())
    }

    override fun draw(g: Grid) {
        g.themed("jump")
        g.scroll = score.toFloat()
        if (!started) {
            g.center(H / 2 - 2, "TAP TO JUMP START", WHITE, W)
            g.center(H / 2, "CONTROLS: TAP / SWIPE LEFT | RIGHT", HUD_C, W)
            hero(g, (H - 3).toDouble())
            return
        }
        if (ground) {
            g.rect(0, groundY, W, H + 1 - groundY, 0xFF8A5A2B.toInt(), 0f, 0f, 4)
            g.rect(0, groundY, W, 0.5, 0xFF4CC15A.toInt(), 3f, 0f, 0)
        }
        for (p in pl) {
            if (p.a) {
                val c = if (p.max == -2) 0xFFB06CFF.toInt() else if (p.max != -1) 0xFFFFC83D.toInt() else 0xFF59C95A.toInt()
                g.rect(p.x - 1, p.y + 0.15, 10, 0.7, c, 8f, 0f, 0)
                g.rect(p.x - 0.8, p.y + 0.2, 9.6, 0.12, alphaOf(0xFFFFFFFF.toInt(), 0.5f), 3f, 0f, 4)
            }
        }
        hero(g, py - 1)
    }

    override fun hud(): List<Seg> {
        val s = floor(score).toInt()
        return listOf(Seg(" BEST:${max(best, s)} | SCORE:${s}m | ZONE: ${s}m", HUD_C))
    }
}
