import SwiftUI

/// Pálya-egységek: a flipper asztala 360×700 egység, a felület ezt skálázza a képernyőre.
let PIN_W = 360.0
let PIN_H = 700.0

/// Fal / terelő szakasz. k: 0 fal, 1 sling (rúgó), 2 egyirányú kapu.
struct PSeg {
    let x1: Double, y1: Double, x2: Double, y2: Double
    let e: Double, t: Double
    let k: Int
}

/// Kör alakú akadály. k: 0 oszlop, 1 pop-bumper.
struct PCirc {
    let x: Double, y: Double, r: Double
    let k: Int
}

/// Flipper (pinball). Rögzített lépésű (1/240 s) fizika: a labda szakasz-, kör- és flipper-ütközéseit a legközelebbi pont
/// alapján számolja. A felület (PinballBoard) csak kirajzolja az itt lévő állapotot.
final class Pinball: TermGame {
    static let BALL_R = 10.0
    static let GRAV = 900.0
    static let DT = 1.0 / 240.0
    static let VMAX = 1700.0
    static let REST = 0.49
    static let UPA = 0.49
    static let FLIP_L = 70.0
    static let LANE_X = 332.0
    static let LANE_Y = 650.0

    private let best: Int
    let ballColor: Color
    private let vibrate: () -> Void

    private var pts = 0
    override var score: Double {
        get { Double(pts) }
        set { }
    }

    // --- a rajzoló által olvasott állapot ---
    var segs: [PSeg] = []
    var circs: [PCirc] = []
    var flash = [Double](repeating: 0, count: 5)
    var sflash = [0.0, 0.0]
    var lamps = [false, false, false]
    var th = [Pinball.REST, Pinball.REST]
    private var thv = [0.0, 0.0]
    var held = [false, false]
    var bx = Pinball.LANE_X
    var by = Pinball.LANE_Y
    private var vx = 0.0
    private var vy = 0.0
    /// 0 = indítóra vár, 1 = játékban, 2 = elveszett labda (bónusz).
    var state = 0
    var ball = 1
    let balls = 3
    var mult = 1
    var charge = 0.0
    var msg = ""
    var msgT = 0.0

    private var bonus = 0
    private var charging = false
    private var chargeT = 0.0
    private var t = 0.0
    private var launchT = -99.0
    private var stuck = 0.0
    private var drainT = 0.0

    init(_ o: GameOpts) {
        best = o.best
        vibrate = o.vibrate
        ballColor = charColorOf(o, "#d5dcf2")
        super.init(20, 20)
        build()
    }

    private func seg(_ a: Double, _ b: Double, _ c: Double, _ d: Double, _ e: Double = 0.5, _ t: Double = 2.0, _ k: Int = 0) {
        segs.append(PSeg(x1: a, y1: b, x2: c, y2: d, e: e, t: t, k: k))
    }

    private func build() {
        let n = 28
        for i in 0..<n {
            let a0 = Double.pi + Double.pi * Double(i) / Double(n)
            let a1 = Double.pi + Double.pi * Double(i + 1) / Double(n)
            seg(180 + 168 * cos(a0), 180 + 168 * sin(a0), 180 + 168 * cos(a1), 180 + 168 * sin(a1), 0.35)
        }
        seg(12, 180, 12, 500); seg(348, 180, 348, 690)
        seg(316, 196, 316, 690)
        seg(316, 660, 348, 660, 0.2)
        seg(12, 500, 82, 592); seg(82, 592, 82, 700)
        seg(316, 500, 246, 592); seg(246, 592, 246, 700)
        seg(48, 450, 92, 522, 0.5, 3, 1); seg(280, 450, 236, 522, 0.5, 3, 1)
        seg(317, 190, 347, 170, 0.3, 2, 2)
        seg(12, 236, 66, 276); seg(316, 236, 262, 276)
        circs.append(PCirc(x: 112, y: 232, r: 22, k: 1)); circs.append(PCirc(x: 216, y: 232, r: 22, k: 1)); circs.append(PCirc(x: 164, y: 300, r: 22, k: 1))
        circs.append(PCirc(x: 56, y: 330, r: 7, k: 0)); circs.append(PCirc(x: 272, y: 330, r: 7, k: 0))
    }

    override var customBoard: Bool { true }
    override func delay() -> Double { 1000.0 / 240.0 }

    override func start() {
        started = true
        ready()
    }

    private func ready() {
        state = 0; bx = Pinball.LANE_X; by = Pinball.LANE_Y; vx = 0; vy = 0; charge = 0; charging = false
    }

    /// Flipper-gomb (side: -1 bal, 1 jobb). Indítóra várva bármelyik gomb tartása tölti a rugót.
    override func hold(_ side: Int, _ down: Bool) {
        if !started || over { return }
        held[side < 0 ? 0 : 1] = down
        if state == 0 {
            if down && !charging { charging = true; chargeT = 0 }
            else if !down && charging && !held[0] && !held[1] { launch() }
        }
    }

    private func launch() {
        charging = false
        let p = chargeT < 0.15 ? 0.88 : max(0.2, charge)
        vy = -(700.0 + 800.0 * p); vx = 0
        state = 1; launchT = t; stuck = 0; charge = 0
        vibrate()
    }

    private func say(_ s: String) { msg = s; msgT = 1.6 }

    private func collideSeg(_ g: PSeg) {
        let dx = g.x2 - g.x1
        let dy = g.y2 - g.y1
        let l2 = dx * dx + dy * dy
        var u = ((bx - g.x1) * dx + (by - g.y1) * dy) / l2
        u = u < 0 ? 0 : (u > 1 ? 1 : u)
        let cx = g.x1 + u * dx
        let cy = g.y1 + u * dy
        let ex = bx - cx
        let ey = by - cy
        let d2 = ex * ex + ey * ey
        let rr = Pinball.BALL_R + g.t
        if d2 >= rr * rr { return }
        if g.k == 2 {
            var qx = dy
            var qy = -dx
            let ln = (qx * qx + qy * qy).squareRoot()
            qx /= ln; qy /= ln
            if qy > 0 { qx = -qx; qy = -qy }
            if (bx - g.x1) * qx + (by - g.y1) * qy < 0 { return }
        }
        var d = d2.squareRoot()
        var nx = 0.0, ny = -1.0
        if d < 1e-6 { d = 1e-6 } else { nx = ex / d; ny = ey / d }
        bx += nx * (rr - d); by += ny * (rr - d)
        let vn = vx * nx + vy * ny
        if vn < 0 {
            let ee = -vn < 40 ? 0.0 : g.e
            vx -= (1 + ee) * vn * nx; vy -= (1 + ee) * vn * ny
            if g.k == 1 && -vn > 60 {
                vx += nx * 260; vy += ny * 260
                pts += 25 * mult; bonus += 25
                sflash[g.x1 < 150 ? 0 : 1] = 1
            }
        }
    }

    private func collideCirc(_ i: Int) {
        let c = circs[i]
        let ex = bx - c.x
        let ey = by - c.y
        let rr = Pinball.BALL_R + c.r
        let d2 = ex * ex + ey * ey
        if d2 >= rr * rr { return }
        var d = d2.squareRoot()
        var nx = 0.0, ny = -1.0
        if d < 1e-6 { d = 1e-6 } else { nx = ex / d; ny = ey / d }
        bx += nx * (rr - d); by += ny * (rr - d)
        var vn = vx * nx + vy * ny
        if vn < 0 { vx -= 1.5 * vn * nx; vy -= 1.5 * vn * ny }
        if c.k == 1 {
            vn = vx * nx + vy * ny
            if vn < 420 { vx += (420 - vn) * nx; vy += (420 - vn) * ny }
            if flash[i] < 0.6 { pts += 100 * mult; bonus += 50 }
            flash[i] = 1
            if !lamps[i] {
                lamps[i] = true
                if lamps[0] && lamps[1] && lamps[2] {
                    lamps[0] = false; lamps[1] = false; lamps[2] = false
                    mult = min(5, mult + 1); pts += 1000 * mult; say("SZORZÓ ×\(mult)!")
                }
            }
        }
    }

    private func collideFlip(_ f: Int) {
        let px = f == 0 ? 82.0 : 246.0
        let py = 592.0
        let sg = f == 0 ? 1.0 : -1.0
        let c = cos(th[f])
        let sn = sin(th[f])
        let ax = sg * c
        let ay = sn
        var u = (bx - px) * ax + (by - py) * ay
        u = u < 0 ? 0 : (u > Pinball.FLIP_L ? Pinball.FLIP_L : u)
        let cx = px + ax * u
        let cy = py + ay * u
        let rad = 9.0 - 4.0 * u / Pinball.FLIP_L
        let ex = bx - cx
        let ey = by - cy
        let d2 = ex * ex + ey * ey
        let rr = Pinball.BALL_R + rad
        if d2 >= rr * rr { return }
        var d = d2.squareRoot()
        var nx = 0.0, ny = -1.0
        if d < 1e-6 { d = 1e-6 } else { nx = ex / d; ny = ey / d }
        bx += nx * (rr - d); by += ny * (rr - d)
        let w = thv[f]
        let sx = w * u * (-sg * sn)
        let sy = w * u * c
        var rx = vx - sx
        var ry = vy - sy
        let vn = rx * nx + ry * ny
        if vn < 0 {
            let ee = -vn < 60 ? 0.0 : 0.3
            rx -= (1 + ee) * vn * nx; ry -= (1 + ee) * vn * ny
            vx = rx + sx; vy = ry + sy
        }
    }

    private func capSpeed() {
        let sp = hypot(vx, vy)
        if sp > Pinball.VMAX { vx *= Pinball.VMAX / sp; vy *= Pinball.VMAX / sp }
    }

    override func tick() {
        if !started { return }
        let dt = Pinball.DT
        t += dt
        if msgT > 0 { msgT -= dt }
        for i in flash.indices { flash[i] = max(0, flash[i] - dt * 4) }
        sflash[0] = max(0, sflash[0] - dt * 4); sflash[1] = max(0, sflash[1] - dt * 4)
        for f in 0...1 {
            let on = held[f] && !over
            let tgt = on ? -Pinball.UPA : Pinball.REST
            let w = on ? 26.0 : 14.0
            let old = th[f]
            var n = old
            if n < tgt { n = min(tgt, n + w * dt) } else if n > tgt { n = max(tgt, n - w * dt) }
            th[f] = n; thv[f] = (n - old) / dt
        }
        if state == 0 {
            if charging { chargeT += dt; charge = min(1, charge + dt / 0.9) }
            bx = Pinball.LANE_X; by = Pinball.LANE_Y
            return
        }
        if state == 2 {
            drainT -= dt
            if drainT <= 0 { nextBall() }
            return
        }
        vy += Pinball.GRAV * dt
        capSpeed()
        bx += vx * dt; by += vy * dt
        for _ in 0..<2 {
            for g in segs { collideSeg(g) }
            for i in circs.indices { collideCirc(i) }
            collideFlip(0); collideFlip(1)
        }
        capSpeed()
        if bx > 316 && by > 640 && hypot(vx, vy) < 60 && t - launchT > 0.5 { ready(); return }
        if hypot(vx, vy) < 10 && bx < 316 {
            stuck += dt
            if stuck > 2.5 { vx += Bool.random() ? -150 : 150; vy -= 200; stuck = 0 }
        } else { stuck = 0 }
        if (by > 668 && bx < 316) || by > 700 {
            if t - launchT < 7.0 {
                say("LABDA MENTVE"); ready()
            } else {
                state = 2; drainT = 1.6
                let b = bonus * mult
                pts += b
                say("BÓNUSZ \(b)")
            }
        }
    }

    private func nextBall() {
        bonus = 0
        if ball >= balls { over = true; drainT = 1e9; return }
        ball += 1
        ready()
    }

    override func hud() -> [Seg] {
        if !started { return [Seg(t: " Koppints a kezdéshez! Bal/jobb gomb = flipper, tartsd az indításhoz.", c: hex("#ffd7ff"))] }
        return [Seg(t: " PONT: \(pts)   LABDA: \(ball)/\(balls)   ×\(mult)   BEST: \(max(best, pts))", c: hex("#ffd7ff"))]
    }
}
