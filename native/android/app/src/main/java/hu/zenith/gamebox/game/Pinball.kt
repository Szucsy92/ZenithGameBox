package hu.zenith.gamebox.game

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** Pálya-egységek: a flipper asztala 360×700 egység, a felület ezt skálázza a képernyőre. */
const val PIN_W = 360.0
const val PIN_H = 700.0

/** Fal / terelő szakasz. k: 0 fal, 1 sling (rúgó), 2 egyirányú kapu. */
class PSeg(val x1: Double, val y1: Double, val x2: Double, val y2: Double, val e: Double, val t: Double, val k: Int)

/** Kör alakú akadály. k: 0 oszlop, 1 pop-bumper. */
class PCirc(val x: Double, val y: Double, val r: Double, val k: Int)

/**
 * Flipper (pinball). Rögzített lépésű (1/240 s) fizika: a labda szakasz-, kör- és flipper-ütközéseit a legközelebbi pont
 * alapján számolja. A felület (PinballBoard) csak kirajzolja az itt lévő állapotot.
 */
class Pinball(o: GameOpts) : TermGame(20, 20) {
    private val best = o.best
    val ballColor: Int = charColorOf(o, "#d5dcf2")
    private val vibrate = o.vibrate

    override val customBoard: Boolean = true
    override fun delay(): Double = 1000.0 / 240.0

    private var pts = 0L
    override var score: Double
        get() = pts.toDouble()
        set(_) {}

    // --- a rajzoló által olvasott állapot ---
    val segs = ArrayList<PSeg>()
    val circs = ArrayList<PCirc>()
    val flash = DoubleArray(5)
    val sflash = DoubleArray(2)
    val lamps = BooleanArray(3)
    val th = doubleArrayOf(REST, REST)
    private val thv = doubleArrayOf(0.0, 0.0)
    val held = booleanArrayOf(false, false)
    var bx = LANE_X
    var by = LANE_Y
    private var vx = 0.0
    private var vy = 0.0
    /** 0 = indítóra vár, 1 = játékban, 2 = elveszett labda (bónusz). */
    var state = 0
    var ball = 1
    val balls = 3
    var mult = 1
    var charge = 0.0
    var msg = ""
    var msgT = 0.0
    var spin = 0.0

    private var bonus = 0L
    private var charging = false
    private var chargeT = 0.0
    private var t = 0.0
    private var launchT = -99.0
    private var stuck = 0.0
    private var drainT = 0.0

    init {
        val n = 28
        for (i in 0 until n) {
            val a0 = PI + PI * i / n
            val a1 = PI + PI * (i + 1) / n
            seg(180 + 168 * cos(a0), 180 + 168 * sin(a0), 180 + 168 * cos(a1), 180 + 168 * sin(a1), 0.35)
        }
        seg(12.0, 180.0, 12.0, 500.0); seg(348.0, 180.0, 348.0, 690.0)
        seg(316.0, 196.0, 316.0, 690.0)
        seg(316.0, 660.0, 348.0, 660.0, 0.2)
        seg(12.0, 500.0, 82.0, 592.0); seg(82.0, 592.0, 82.0, 700.0)
        seg(316.0, 500.0, 246.0, 592.0); seg(246.0, 592.0, 246.0, 700.0)
        seg(48.0, 450.0, 92.0, 522.0, 0.5, 3.0, 1); seg(280.0, 450.0, 236.0, 522.0, 0.5, 3.0, 1)
        seg(317.0, 190.0, 347.0, 170.0, 0.3, 2.0, 2)
        seg(12.0, 236.0, 66.0, 276.0); seg(316.0, 236.0, 262.0, 276.0)
        circs.add(PCirc(112.0, 232.0, 22.0, 1)); circs.add(PCirc(216.0, 232.0, 22.0, 1)); circs.add(PCirc(164.0, 300.0, 22.0, 1))
        circs.add(PCirc(56.0, 330.0, 7.0, 0)); circs.add(PCirc(272.0, 330.0, 7.0, 0))
    }

    private fun seg(a: Double, b: Double, c: Double, d: Double, e: Double = 0.5, t: Double = 2.0, k: Int = 0) {
        segs.add(PSeg(a, b, c, d, e, t, k))
    }

    override fun start() {
        started = true
        ready()
    }

    private fun ready() {
        state = 0; bx = LANE_X; by = LANE_Y; vx = 0.0; vy = 0.0; charge = 0.0; charging = false
    }

    /** Flipper-gomb (side: -1 bal, 1 jobb). Indítóra várva bármelyik gomb tartása tölti a rugót. */
    override fun hold(side: Int, down: Boolean) {
        if (!started || over) return
        held[if (side < 0) 0 else 1] = down
        if (state == 0) {
            if (down && !charging) { charging = true; chargeT = 0.0 }
            else if (!down && charging && !held[0] && !held[1]) launch()
        }
    }

    private fun launch() {
        charging = false
        val p = if (chargeT < 0.15) 0.88 else max(0.2, charge)
        vy = -(700.0 + 800.0 * p); vx = 0.0
        state = 1; launchT = t; stuck = 0.0; charge = 0.0
        vibrate(18)
    }

    private fun say(s: String) { msg = s; msgT = 1.6 }

    private fun collideSeg(g: PSeg) {
        val dx = g.x2 - g.x1
        val dy = g.y2 - g.y1
        val l2 = dx * dx + dy * dy
        var u = ((bx - g.x1) * dx + (by - g.y1) * dy) / l2
        u = if (u < 0.0) 0.0 else if (u > 1.0) 1.0 else u
        val cx = g.x1 + u * dx
        val cy = g.y1 + u * dy
        val ex = bx - cx
        val ey = by - cy
        val d2 = ex * ex + ey * ey
        val rr = BALL_R + g.t
        if (d2 >= rr * rr) return
        if (g.k == 2) {
            var qx = dy
            var qy = -dx
            val ln = sqrt(qx * qx + qy * qy)
            qx /= ln; qy /= ln
            if (qy > 0.0) { qx = -qx; qy = -qy }
            if ((bx - g.x1) * qx + (by - g.y1) * qy < 0.0) return
        }
        var d = sqrt(d2)
        val nx: Double
        val ny: Double
        if (d < 1e-6) { nx = 0.0; ny = -1.0; d = 1e-6 } else { nx = ex / d; ny = ey / d }
        bx += nx * (rr - d); by += ny * (rr - d)
        val vn = vx * nx + vy * ny
        if (vn < 0.0) {
            val ee = if (-vn < 40.0) 0.0 else g.e
            vx -= (1.0 + ee) * vn * nx; vy -= (1.0 + ee) * vn * ny
            if (g.k == 1 && -vn > 60.0) {
                vx += nx * 260.0; vy += ny * 260.0
                pts += 25L * mult; bonus += 25
                sflash[if (g.x1 < 150.0) 0 else 1] = 1.0
                vibrate(8)
            }
        }
    }

    private fun collideCirc(i: Int) {
        val c = circs[i]
        val ex = bx - c.x
        val ey = by - c.y
        val rr = BALL_R + c.r
        val d2 = ex * ex + ey * ey
        if (d2 >= rr * rr) return
        var d = sqrt(d2)
        val nx: Double
        val ny: Double
        if (d < 1e-6) { nx = 0.0; ny = -1.0; d = 1e-6 } else { nx = ex / d; ny = ey / d }
        bx += nx * (rr - d); by += ny * (rr - d)
        var vn = vx * nx + vy * ny
        if (vn < 0.0) { vx -= 1.5 * vn * nx; vy -= 1.5 * vn * ny }
        if (c.k == 1) {
            vn = vx * nx + vy * ny
            if (vn < 420.0) { vx += (420.0 - vn) * nx; vy += (420.0 - vn) * ny }
            if (flash[i] < 0.6) { pts += 100L * mult; bonus += 50; vibrate(10) }
            flash[i] = 1.0
            if (!lamps[i]) {
                lamps[i] = true
                if (lamps[0] && lamps[1] && lamps[2]) {
                    lamps[0] = false; lamps[1] = false; lamps[2] = false
                    mult = min(5, mult + 1); pts += 1000L * mult; say("SZORZÓ ×$mult!")
                }
            }
        }
    }

    private fun collideFlip(f: Int) {
        val px = if (f == 0) 82.0 else 246.0
        val py = 592.0
        val sg = if (f == 0) 1.0 else -1.0
        val c = cos(th[f])
        val sn = sin(th[f])
        val ax = sg * c
        val ay = sn
        var u = (bx - px) * ax + (by - py) * ay
        u = if (u < 0.0) 0.0 else if (u > FLIP_L) FLIP_L else u
        val cx = px + ax * u
        val cy = py + ay * u
        val rad = 9.0 - 4.0 * u / FLIP_L
        val ex = bx - cx
        val ey = by - cy
        val d2 = ex * ex + ey * ey
        val rr = BALL_R + rad
        if (d2 >= rr * rr) return
        var d = sqrt(d2)
        val nx: Double
        val ny: Double
        if (d < 1e-6) { nx = 0.0; ny = -1.0; d = 1e-6 } else { nx = ex / d; ny = ey / d }
        bx += nx * (rr - d); by += ny * (rr - d)
        val w = thv[f]
        val sx = w * u * (-sg * sn)
        val sy = w * u * c
        var rx = vx - sx
        var ry = vy - sy
        val vn = rx * nx + ry * ny
        if (vn < 0.0) {
            val ee = if (-vn < 60.0) 0.0 else 0.3
            rx -= (1.0 + ee) * vn * nx; ry -= (1.0 + ee) * vn * ny
            vx = rx + sx; vy = ry + sy
        }
    }

    private fun capSpeed() {
        val sp = hypot(vx, vy)
        if (sp > VMAX) { vx *= VMAX / sp; vy *= VMAX / sp }
    }

    override fun tick() {
        if (!started) return
        val dt = DT
        t += dt
        spin += dt
        if (msgT > 0.0) msgT -= dt
        for (i in flash.indices) flash[i] = max(0.0, flash[i] - dt * 4.0)
        sflash[0] = max(0.0, sflash[0] - dt * 4.0); sflash[1] = max(0.0, sflash[1] - dt * 4.0)
        for (f in 0..1) {
            val tgt = if (held[f] && !over) -UPA else REST
            val w = if (held[f] && !over) 26.0 else 14.0
            val old = th[f]
            var n = old
            if (n < tgt) n = min(tgt, n + w * dt) else if (n > tgt) n = max(tgt, n - w * dt)
            th[f] = n; thv[f] = (n - old) / dt
        }
        if (state == 0) {
            if (charging) { chargeT += dt; charge = min(1.0, charge + dt / 0.9) }
            bx = LANE_X; by = LANE_Y
            return
        }
        if (state == 2) {
            drainT -= dt
            if (drainT <= 0.0) nextBall()
            return
        }
        vy += GRAV * dt
        capSpeed()
        bx += vx * dt; by += vy * dt
        for (pass in 0..1) {
            for (g in segs) collideSeg(g)
            for (i in circs.indices) collideCirc(i)
            collideFlip(0); collideFlip(1)
        }
        capSpeed()
        if (bx > 316.0 && by > 640.0 && hypot(vx, vy) < 60.0 && t - launchT > 0.5) { ready(); return }
        if (hypot(vx, vy) < 10.0 && bx < 316.0) {
            stuck += dt
            if (stuck > 2.5) { vx += if (Math.random() < 0.5) -150.0 else 150.0; vy -= 200.0; stuck = 0.0 }
        } else stuck = 0.0
        if ((by > 668.0 && bx < 316.0) || by > 700.0) {
            if (t - launchT < 7.0) {
                say("LABDA MENTVE"); ready()
            } else {
                state = 2; drainT = 1.6
                val b = bonus * mult
                pts += b
                say("BÓNUSZ $b")
                vibrate(40)
            }
        }
    }

    private fun nextBall() {
        bonus = 0
        if (ball >= balls) { over = true; drainT = 1e9; return }
        ball++
        ready()
    }

    override fun draw(g: Grid) {}

    override fun hud(): List<Seg> {
        val s = pts.toInt()
        return if (!started) listOf(Seg(" Koppints a kezdéshez! Bal/jobb gomb = flipper, tartsd az indításhoz.", HUD_COLOR))
        else listOf(Seg(" PONT: $s   LABDA: $ball/$balls   ×$mult   BEST: ${max(best, s)}", HUD_COLOR))
    }

    companion object {
        val HUD_COLOR = hex("#ffd7ff")
        const val BALL_R = 10.0
        const val GRAV = 900.0
        const val DT = 1.0 / 240.0
        const val VMAX = 1700.0
        const val REST = 0.49
        const val UPA = 0.49
        const val FLIP_L = 70.0
        const val LANE_X = 332.0
        const val LANE_Y = 650.0
    }
}
