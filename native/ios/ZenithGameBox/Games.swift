import SwiftUI

// MARK: - Bird

final class Bird: TermGame {
    private let best: Int
    private let bodyC: Color
    private let YELLOW = hex("#ffff00"), RED = hex("#ff0000"), WHITE = hex("#ffffff"), ORANGE = hex("#ff5f00")
    private let LGREEN = hex("#55ff55"), CYAN = hex("#00ffff")
    private let BG1 = hex("#5f00af"), BG2 = hex("#00005f"), BG3 = hex("#5f0000")
    private let gap = 6
    private let birdX = 10
    private let flapV = -0.5
    private var birdY = 9.0
    private var vel = 0.0
    private var pipeX = 58.0
    private var gapY = 4
    private var flap = false
    private var dist = 0.0

    init(_ o: GameOpts) { best = o.best; bodyC = charColorOf(o, "#ffd23f"); super.init(58, 19) }

    override func start() { started = true; vel = flapV }
    override func tap(_ col: Int, _ side: Int) { flap = true }
    override func drag(_ dx: Double) { if abs(dx) >= 0.5 { flap = true } }

    override func tick() {
        if !started || over { return }
        if flap { vel = flapV; flap = false }
        vel = min(0.48, vel + 0.026)
        birdY += vel
        let stepX = min(0.7, 0.28 + score * 0.014)
        pipeX -= stepX; dist += stepX
        if pipeX < 1 { pipeX = Double(W); gapY = rnd(H - gap - 2) + 2; score += 1 }
        if birdY < 1 { birdY = 1; over = true }
        if birdY > Double(H) { birdY = Double(H); over = true }
        if !over && Double(birdX + 2) >= pipeX && Double(birdX) <= pipeX + 3 && (birdY < Double(gapY) || birdY >= Double(gapY + gap)) { over = true }
    }

    private func bird(_ g: Grid, _ y: Double, _ up: Bool) {
        let cx = Double(birdX - 1) + 1.5
        let cy = y + 0.5
        let ink = hex("#2b1a08")
        // sötét körvonal (teljesen fedő, nem átlátszó)
        g.tri(cx - 1.25, cy - 0.2, cx - 2.3, cy - 0.6, cx - 1.25, cy + 0.42, ink)
        g.ell(cx, cy, 1.62, 0.66, ink, 0)
        g.tri(cx + 1.2, cy - 0.26, cx + 2.3, cy + 0.08, cx + 1.2, cy + 0.42, ink)
        // kitöltés
        g.tri(cx - 1.3, cy - 0.1, cx - 2.1, cy - 0.45, cx - 1.3, cy + 0.3, tdark(bodyC, 0.4))
        g.ell(cx, cy, 1.5, 0.55, bodyC, 0)
        g.ell(cx - 0.1, cy + 0.22, 0.95, 0.2, tlight(bodyC, 0.45), 0)
        g.ell(cx - 0.35, cy + (up ? -0.2 : 0.14), 0.7, 0.22, tdark(bodyC, 0.22), 0)
        g.tri(cx + 1.25, cy - 0.12, cx + 2.15, cy + 0.08, cx + 1.25, cy + 0.28, hex("#ff7a1a"))
        g.disc(cx + 0.55, cy - 0.18, 0.32, Color.white)
        g.disc(cx + 0.65, cy - 0.18, 0.15, hex("#111111"))
    }

    override func draw(_ g: Grid) {
        let s = score
        g.themed("bird", s < 20 ? hex("#3b8be8") : (s < 40 ? hex("#7b4fd0") : hex("#c0392b")))
        g.scroll = dist
        if !started {
            g.center(birdY, "TAP TO START", WHITE, W)
            bird(g, birdY, false)
            return
        }
        let wall = s < 20 ? hex("#3fbf4a") : (s < 40 ? hex("#2fb5c9") : hex("#d9453a"))
        if pipeX >= 1 && pipeX <= Double(W) {
            let x = pipeX - 1
            let topH = Double(gapY - 1)
            if topH > 0 {
                g.rect(x, 1, 4, topH, wall, 3, 0, 1)
                g.rect(x - 0.3, Double(gapY) - 1.0, 4.6, 1.0, wall, 5, 0, 1)
            }
            let botY = Double(gapY + gap)
            if botY <= Double(H) {
                g.rect(x, botY, 4, Double(H) + 1 - botY, wall, 3, 0, 1)
                g.rect(x - 0.3, botY, 4.6, 1.0, wall, 5, 0, 1)
            }
        }
        bird(g, birdY, vel < 0)
    }

    override func hud() -> [Seg] {
        [Seg(t: " SCORE: ", c: WHITE), Seg(t: String(Int(score)), c: CYAN), Seg(t: "   BEST: ", c: WHITE), Seg(t: String(max(best, Int(score))), c: YELLOW)]
    }
}

// MARK: - Dino

final class Dino: TermGame {
    private let best: Int
    private let WHITE = hex("#ffffff"), BLACK = hex("#000000"), BG = hex("#eeeeee"), BORDER = hex("#585858")
    private let CLOUD = hex("#bcbcbc"), GROUNDC = hex("#808080"), CACTUS = hex("#00aa00")
    private let DINOA = hex("#af87ff"), DINOB = hex("#af5fff")
    private let ground = 17
    private let dinoX = 8
    private let jumpV = -0.65
    private let maxFall = 0.6
    private let clouds: [(Int, Int)] = [(4, 1), (27, 5), (50, 3)]
    private var dinoY = 17.0
    private var vel = 0.0
    private var cactusX = 58.0
    private var cactusH = 3
    private var speed = 0.4
    private var jump = false
    private var dist = 0.0

    private let skin: Color
    init(_ o: GameOpts) { best = o.best; skin = charColorOf(o, "#6bd96b"); super.init(58, 19) }

    override func start() { started = true; vel = jumpV }
    override func tap(_ col: Int, _ side: Int) { jump = true }
    override func drag(_ dx: Double) { if abs(dx) >= 0.5 { jump = true } }

    override func tick() {
        if !started || over { return }
        if jump { if dinoY >= Double(ground) { vel = jumpV }; jump = false }
        vel = min(maxFall, vel + 0.026)
        dinoY = min(Double(ground), dinoY + vel)
        cactusX -= speed
        dist += speed
        if cactusX < -3 {
            cactusX = Double(W); cactusH = rnd(2) + 2; score += 1
            if Int(score) % 5 == 0 { speed = min(0.9, speed + 0.075) }
        }
        if Double(dinoX + 4) >= cactusX && Double(dinoX) <= cactusX + 2 && dinoY >= Double(ground - cactusH + 1) { over = true }
    }

    private func wrapD(_ v: Double, _ m: Double) -> Double {
        let r = v.truncatingRemainder(dividingBy: m)
        return r < 0 ? r + m : r
    }

    private func dinoSprite(_ g: Grid) {
        let x0 = Double(dinoX - 1)
        let y0 = dinoY - 1
        let body = skin, dark = tdark(skin, 0.35)
        let air = dinoY < Double(ground)
        let phase = Int(nowSec() * 1000 / 90) % 2 == 0
        let h1 = (air || phase) ? 0.55 : 0.3
        let h2 = (air || !phase) ? 0.55 : 0.3
        g.rect(x0 + 1.25, y0 + 2.0 - h1, 0.62, h1, dark, 3, 0, 4)
        g.rect(x0 + 2.45, y0 + 2.0 - h2, 0.62, h2, dark, 3, 0, 4)
        g.tri(x0 + 0.0, y0 + 0.95, x0 + 1.3, y0 + 0.55, x0 + 1.3, y0 + 1.35, dark)
        g.rect(x0 + 0.9, y0 + 0.5, 2.6, 1.1, body, 10, 0, 0)
        g.rect(x0 + 1.2, y0 + 1.18, 2.0, 0.28, tlight(skin, 0.5), 4, 0, 4)
        g.rect(x0 + 2.9, y0 + 0.0, 2.05, 0.9, body, 9, 0, 0)
        for i in 0...2 {
            let o = Double(i) * 0.7
            g.tri(x0 + 1.1 + o, y0 + 0.55, x0 + 1.4 + o, y0 + 0.15, x0 + 1.7 + o, y0 + 0.55, dark)
        }
        g.disc(x0 + 4.1, y0 + 0.3, 0.22, Color.white)
        g.disc(x0 + 4.2, y0 + 0.3, 0.1, hex("#111111"))
        g.rect(x0 + 3.9, y0 + 0.62, 0.95, 0.08, dark, 0, 0, 4)
    }

    override func draw(_ g: Grid) {
        g.themed("dino")
        g.scroll = dist
        // talaj
        g.rect(0, ground + 1, W, H - ground, hex("#d9a35f"), 0, 0, 4)
        g.rect(0, ground + 1, W, 0.2, hex("#8a5a2b"), 0, 0, 4)
        for i in 0..<16 {
            let x = wrapD(Double(i) * 3.7 - dist, Double(W))
            g.rect(x, Double(ground) + 1.55 + Double(i % 3) * 0.3, 0.5 + Double(i % 3) * 0.25, 0.14, hex("#b5834a"), 2, 0, 4)
        }
        if !started {
            g.center(H / 2, " TAP TO START ", hex("#4a230c"), W)
            dinoSprite(g)
            return
        }
        if cactusX >= 1 && cactusX <= Double(W - 3) {
            let x0 = cactusX - 1
            let hh = Double(cactusH)
            let top = Double(ground - cactusH + 1)
            let c = hex("#3fa24f")
            g.rect(x0 + 1.0, top, 1.0, hh, c, 7, 0, 1)
            g.rect(x0 + 0.1, top + hh * 0.42, 1.0, 0.45, c, 5, 0, 1)
            g.rect(x0 + 0.1, top + hh * 0.12, 0.45, hh * 0.5, c, 5, 0, 1)
            g.rect(x0 + 1.95, top + hh * 0.55, 1.0, 0.45, c, 5, 0, 1)
            g.rect(x0 + 2.5, top + hh * 0.25, 0.45, hh * 0.55, c, 5, 0, 1)
        }
        dinoSprite(g)
    }

    override func hud() -> [Seg] {
        let r = (speed / 0.4 * 10).rounded() / 10
        let rs = r == r.rounded(.down) ? String(Int(r)) : String(r)
        return [Seg(t: " HI: \(max(best, Int(score))) | SCORE: \(Int(score)) | SPEED: \(rs) ", c: WHITE)]
    }
}

// MARK: - Pong

let PONG_BALLS = ["🟠", "🔵", "🟢", "🟣", "🟡", "🔴"]
let PONG_PADS = ["#5fd7ff", "#ffff00", "#af87ff"]

final class Pong: TermGame {
    private let best: Int
    private let BG = hex("#1a0233"), BORDER = hex("#af87ff"), GLOW = hex("#d787ff"), HUDC = hex("#ffd7ff"), WHITE = hex("#e5e5e5")
    private let BLK: [Int: Color] = [1: hex("#ff00ff"), 2: hex("#00afff"), 3: hex("#ffff00"), 4: hex("#00ff00"), 5: hex("#ff0000")]
    private let speedStart = 0.30, speedAccel = 0.025
    private let levelGap = 10, maxLevel = 10
    private let wallLife = 9.0
    private let basePw = 20
    private let paddleY = 19
    private let jumpX = 6.0
    private let ball: String
    private let pad: Color

    private var pw = 20
    private var px = 19.0
    private var target = 19.0
    private var speedOffset = 0
    private var yellowEnd = 0.0, greenEnd = 0.0, redEnd = 0.0
    private var bx = 29.0, by = 9.0
    private var dx = 1.0, dy = -1.0
    private var wallX = 0, wallY = -1, wallType = 1
    private var wallDie = 0.0
    private var level = 1
    private var impulse = 0.0
    private var trX = [Double](repeating: 0, count: 8)
    private var trY = [Double](repeating: 0, count: 8)
    private var trN = 0

    init(_ o: GameOpts) {
        best = o.best
        let b = o.opts["ball"] ?? ""
        ball = b.isEmpty ? PONG_BALLS[0] : b
        let p = o.opts["pad"] ?? ""
        pad = hex(p.isEmpty ? PONG_PADS[0] : p)
        super.init(58, 19)
        dx = rnd(2) != 0 ? 1 : -1
    }

    private func clampPX() {
        let hi = Double(W - pw + 1)
        target = max(1, min(hi, target))
        px = max(1, min(hi, px))
    }

    override func tap(_ col: Int, _ side: Int) {
        target += Double(side) * jumpX
        impulse = Double(side)
        clampPX()
    }

    override func drag(_ d: Double) {
        target += d
        if d != 0 { impulse = d < 0 ? -1 : 1 }
        clampPX()
    }

    override func tick() {
        if !started || over { return }
        let t = nowSec()
        level = max(1, min(maxLevel, Int((score / Double(levelGap)).rounded(.down)) + 1 + speedOffset))
        let inc = speedStart + Double(level - 1) * speedAccel
        var mod = 0
        if t < greenEnd { mod += 4 }
        if t < redEnd { mod -= 5 }
        pw = max(4, basePw + mod)
        clampPX()
        px += (target - px) * 0.28
        if wallY != -1 && t >= wallDie { wallY = -1 }

        let previousY = by
        bx += dx * inc
        by += dy * inc
        if wallY == -1 && rnd(300) == 0 {
            wallY = rnd(8) + 3
            wallX = rnd(W - 6) + 2
            wallDie = t + wallLife
            wallType = level >= 2 ? rnd(5) + 1 : [1, 3, 4, 5][rnd(4)]
        }
        if bx <= 1 { dx = -dx; bx = 1 }
        if bx >= Double(W - 1) { dx = -dx; bx = Double(W - 1) }
        if by <= 1 { dy = 1; by = 1 }
        if wallY != -1 && min(previousY, by) <= Double(wallY) && max(previousY, by) >= Double(wallY) && bx + 1 >= Double(wallX) && bx <= Double(wallX + 3) {
            dy = -dy
            wallY = -1
            if wallType == 1 { score += 2 }
            if wallType == 2 { speedOffset -= 2 }
            if wallType == 3 { yellowEnd = t + 7 }
            if wallType == 4 { greenEnd = t + 10 }
            if wallType == 5 { redEnd = t + 5 }
        }
        if dy > 0 && previousY < Double(paddleY - 1) && by >= Double(paddleY - 1) {
            if bx + 1 >= px && bx < px + Double(pw) {
                let offset = (bx + 0.5 - (px + Double(pw) / 2)) / (Double(pw) / 2)
                dx = max(-1.35, min(1.35, offset * 1.15 + impulse * 0.12))
                if abs(dx) < 0.25 { dx = dx < 0 ? -0.25 : 0.25 }
                impulse = 0
                by = Double(paddleY - 1); dy = -1; score += 1
            } else if t < yellowEnd {
                by = Double(paddleY - 1); dy = -1
            }
        }
        if by >= Double(H) { by = Double(H); over = true }
        for i in stride(from: 7, to: 0, by: -1) { trX[i] = trX[i - 1]; trY[i] = trY[i - 1] }
        trX[0] = bx; trY[0] = by
        if trN < 8 { trN += 1 }
    }

    private func ballColor() -> Color {
        switch ball {
        case "🟠": return hex("#ff9a1f")
        case "🔵": return hex("#3f8cff")
        case "🟢": return hex("#34d56b")
        case "🟣": return hex("#a95cff")
        case "🟡": return hex("#ffe03a")
        default: return hex("#ff4545")
        }
    }

    override func draw(_ g: Grid) {
        g.themed("pong")
        let t = nowSec()
        if started && t < yellowEnd { g.rect(0, Double(paddleY) + 0.6, W, 0.28, BLK[3] ?? WHITE, 3, 8, 4) }
        if wallY != -1 { g.rect(wallX - 1, Double(wallY) + 0.08, 4, 0.84, BLK[wallType] ?? WHITE, 8, 10, 0) }
        g.rect(px - 1, Double(paddleY) + 0.08, pw, 0.84, pad, 9, 10, 0)
        g.rect(px - 1 + 0.4, Double(paddleY) + 0.16, Double(pw) - 0.8, 0.12, Color.white.opacity(0.55), 3, 0, 4)
        let bc = ballColor()
        if started {
            for i in 1..<max(1, trN) {
                g.disc(trX[i], trY[i] + 0.5, 0.62 - Double(i) * 0.065, bc.opacity(0.38 - Double(i) * 0.04))
            }
        }
        g.disc(bx, by + 0.5, 0.7, bc, 9)
        if !started {
            g.center(H / 2, "TAP TO START", WHITE, W)
            g.center(H / 2 + 2, "DRAG / TAP: MOVE (LEFT SIDE / RIGHT SIDE)", HUDC, W)
        }
    }

    override func hud() -> [Seg] {
        let t = nowSec()
        let bar = (0..<maxLevel).map { $0 < level ? "█" : "░" }.joined()
        let s = Int(score)
        var out = [Seg(t: " BEST:\(max(best, s)) | SCORE:\(s) | LVL:\(level)/\(maxLevel) [\(bar)]", c: HUDC)]
        if t < yellowEnd { out.append(Seg(t: "  SHIELD:\(Int((yellowEnd - t).rounded(.up)))s", c: BLK[3] ?? WHITE)) }
        if t < greenEnd { out.append(Seg(t: "  WIDE:\(Int((greenEnd - t).rounded(.up)))s", c: BLK[4] ?? WHITE)) }
        if t < redEnd { out.append(Seg(t: "  NARROW:\(Int((redEnd - t).rounded(.up)))s", c: BLK[5] ?? WHITE)) }
        return out
    }
}

// MARK: - Space

let SPACE_BULLETS: [(String, String)] = [("YELLOW", "#ffff00"), ("RED", "#ff0000"), ("BLUE", "#00afff"), ("GREEN", "#00ff00")]
let SPACE_SHIPS = ["╞═❯✦❮═╡", "«═╦╩╦═»", "▄█▀█▀█▄", "╪═▶█◀═╪"]

final class Space: TermGame {
    private struct Bullet { var a = false; var x = 0.0; var y = 0.0 }
    private let best: Int
    private let START_X: [Double] = [4, 12, 20, 28, 36, 44]
    private let ENEMY = ["👾", "🛸", "👽"]
    private let BG = hex("#0e011c"), BORDER = hex("#af87ff"), GLOW = hex("#d787ff"), WHITE = hex("#e5e5e5"), PURPLE = hex("#af87ff")
    private let YELLOW = hex("#ffff00"), RED = hex("#ff0000"), HUDC = hex("#ffd7ff"), BLUE = hex("#00afff"), GREEN = hex("#00ff00")
    private let bulletC: Color
    private let bulletLabel: String
    private let ship: String
    private let tint: Color

    private var px = 24.0, target = 24.0
    private var bullets = [Bullet](repeating: Bullet(), count: 6)
    private var ex = [Double](repeating: 0, count: 18)
    private var ey = [Double](repeating: 0, count: 18)
    private var ea = [Bool](repeating: true, count: 18)
    private var et = [Int](repeating: 0, count: 18)
    private var dirv = 1
    private var espeed = 6
    private var wave = 1
    private var fireTick = 0
    private var pwActive = false
    private var pwX = 0.0, pwY = 0.0
    private var pwType = 2
    private var carrier = -1
    private var mode = 1
    private var pwExpiry = 0.0
    private var fire = false

    init(_ o: GameOpts) {
        best = o.best
        let found = SPACE_BULLETS.first { $0.0 == o.opts["bullet"] }
        bulletC = hex(found?.1 ?? "#ffff00")
        bulletLabel = found?.0 ?? "YELLOW"
        let s = o.opts["ship"] ?? ""
        ship = s.isEmpty ? SPACE_SHIPS[0] : s
        tint = charColorOf(o, "#af87ff")
        super.init(56, 19)
        resetEnemies()
    }

    private func resetEnemies() {
        for i in 0..<18 {
            ex[i] = START_X[i % 6]
            ey[i] = Double(2 + 2 * (i / 6))
            ea[i] = true
        }
    }

    private func shoot(_ x: Double) {
        if let i = bullets.firstIndex(where: { !$0.a }) {
            bullets[i].a = true; bullets[i].x = x; bullets[i].y = 17
        }
    }

    override func delay() -> Double { 15 }
    override func tap(_ col: Int, _ side: Int) { target = max(0, min(49, target + Double(side * 4))); fire = true }
    override func drag(_ dx: Double) { target = max(0, min(49, target + dx)) }

    override func tick() {
        if !started || over { return }
        let t = nowSec()
        px += (target - px) * 0.24
        if fire || fireTick <= 0 {
            fire = false
            fireTick = 15
            if mode == 1 { shoot(px + 3) }
            if mode == 2 { shoot(px + 2); shoot(px + 4) }
            if mode == 3 { shoot(px + 1); shoot(px + 3); shoot(px + 5) }
        }
        fireTick -= 1
        if mode > 1 && t >= pwExpiry { mode = 1 }
        if pwActive {
            pwY += 0.14
            if pwY >= 17.5 && pwX + 1 >= px && pwX <= px + 6 { pwActive = false; mode = pwType; pwExpiry = t + 10 }
            if pwY > 19 { pwActive = false }
        }
        for bi in 0..<bullets.count {
            if !bullets[bi].a { continue }
            let previousY = bullets[bi].y
            bullets[bi].y -= 0.45
            if bullets[bi].y < 2 { bullets[bi].a = false; continue }
            for i in 0..<18 {
                let enemyX = ex[i], enemyY = ey[i]
                if ea[i] && bullets[bi].y <= enemyY && previousY >= enemyY && bullets[bi].x >= enemyX - 0.5 && bullets[bi].x <= enemyX + 2 {
                    ea[i] = false; bullets[bi].a = false; score = min(99999, score + 10)
                    if i == carrier { pwActive = true; pwX = enemyX; pwY = bullets[bi].y; carrier = -1 }
                    break
                }
            }
        }
        var shift = false
        for i in 0..<18 {
            let x = ex[i]
            if ea[i] && ((dirv == 1 && x >= 53) || (dirv == -1 && x <= 0)) { shift = true }
        }
        if shift {
            dirv = -dirv
            for i in 0..<18 {
                ey[i] += 1
                if ea[i] && ey[i] >= 17 { over = true }
            }
        } else {
            for i in 0..<18 { ex[i] += Double(dirv) / Double(espeed + 4) }
        }
        if !ea.contains(true) {
            wave += 1
            let wt = rnd(3)
            resetEnemies(); et = [Int](repeating: wt, count: 18)
            dirv = 1; pwActive = false
            if wave == 4 { carrier = -1 } else { carrier = rnd(18); pwType = mode == 1 ? 2 : 3 }
            if espeed > 1 { espeed -= 1 }
        }
    }

    private func drawShip(_ g: Grid, _ flick: Double) {
        let v = max(0, SPACE_SHIPS.firstIndex(of: ship) ?? 0)
        let bodyC = tint
        let wingC = tdark(tint, 0.32)
        let span = [3.5, 3.3, 2.7, 3.0][v]
        let cx = px + 3.5
        let y0 = 17.25
        g.tri(cx - 0.3, y0 + 1.75, cx, y0 + 1.75 + 0.3 + 0.25 * flick, cx + 0.3, y0 + 1.75, hex("#ffa23a"))
        g.tri(cx - span, y0 + 1.75, cx - 0.5, y0 + 0.45, cx - 0.5, y0 + 1.75, wingC)
        g.tri(cx + span, y0 + 1.75, cx + 0.5, y0 + 0.45, cx + 0.5, y0 + 1.75, wingC)
        g.rect(cx - 0.55, y0 + 0.05, 1.1, 1.7, bodyC, 8, 8, 1)
        g.tri(cx - 0.55, y0 + 0.12, cx, y0 - 0.5, cx + 0.55, y0 + 0.12, bodyC)
        g.ell(cx, y0 + 0.75, 0.26, 0.24, hex("#9fe8ff"))
    }

    private func drawEnemy(_ g: Grid, _ i: Int, _ col: Color, _ t: Double) {
        let x = ex[i], y = ey[i]
        let cx = x + 1.0
        let white = Color.white, black = hex("#111111")
        switch et[i] {
        case 0:
            g.rect(x + 0.35, y - 0.02, 0.12, 0.22, col, 0, 0, 4)
            g.rect(x + 1.53, y - 0.02, 0.12, 0.22, col, 0, 0, 4)
            g.rect(x + 0.1, y + 0.15, 1.8, 0.68, col, 7, 7, 0)
            g.rect(x + 0.2, y + 0.78, 0.4, 0.22, col, 2, 0, 4)
            g.rect(x + 1.4, y + 0.78, 0.4, 0.22, col, 2, 0, 4)
            g.disc(x + 0.62, y + 0.45, 0.18, white)
            g.disc(x + 1.38, y + 0.45, 0.18, white)
            g.disc(x + 0.66, y + 0.47, 0.08, black)
            g.disc(x + 1.42, y + 0.47, 0.08, black)
        case 1:
            g.ell(cx, y + 0.32, 0.55, 0.26, hex("#9fe8ff"))
            g.ell(cx, y + 0.6, 1.0, 0.24, col, 7)
            for k in -1...1 {
                g.disc(cx + Double(k) * 0.55, y + 0.62, 0.1, Int(t * 6) % 3 == k + 1 ? white : hex("#ffe03a"))
            }
        default:
            g.ell(cx, y + 0.45, 0.85, 0.42, col, 7)
            g.ell(cx - 0.42, y + 0.45, 0.3, 0.14, black)
            g.ell(cx + 0.42, y + 0.45, 0.3, 0.14, black)
        }
    }

    override func draw(_ g: Grid) {
        g.themed("space")
        let t = nowSec()
        let flick = 0.5 + 0.5 * sin(t * 40)
        if !started {
            g.center(5, "TAP TO START", WHITE, W)
            g.center(7, "DRAG: MOVE (LEFT / RIGHT)", HUDC, W)
            g.center(9, "TAP: SHOOT  |  CATCH THE DROPPED POWER-UPS", BLUE, W)
            g.center(12, "[ ARSENAL SETUP ]", YELLOW, W)
            g.inner(5, 13, "BULLET: ", WHITE); g.inner(13, 13, bulletLabel, bulletC)
            g.inner(20, 13, " | SHIP:", WHITE)
            drawShip(g, flick)
            return
        }
        if pwActive {
            let cx = pwX + 1.0, cy = pwY + 0.5
            let pulse = 0.5 + 0.5 * sin(t * 8)
            if pwType == 2 {
                g.disc(cx, cy, 0.9 + 0.2 * pulse, hex("#ff9a1f").opacity(0.3))
                g.tri(cx - 0.7, cy, cx, cy - 0.5, cx + 0.7, cy, hex("#ffb347"))
                g.tri(cx - 0.7, cy, cx, cy + 0.5, cx + 0.7, cy, hex("#e0701a"))
            } else {
                g.disc(cx, cy, 0.9 + 0.2 * pulse, hex("#ffe03a").opacity(0.3))
                g.tri(cx - 0.8, cy + 0.25, cx, cy - 0.6, cx + 0.8, cy + 0.25, hex("#ffe03a"))
                g.tri(cx - 0.8, cy - 0.15, cx, cy + 0.5, cx + 0.8, cy - 0.15, hex("#ffc107"))
            }
        }
        let r3 = wave % 2 == 1 ? hex("#4ce06a") : hex("#4cb8ff")
        for i in 0..<18 where ea[i] {
            drawEnemy(g, i, i < 6 ? hex("#b48cff") : (i < 12 ? hex("#ffd43b") : r3), t)
        }
        for b in bullets where b.a { g.rect(b.x + 0.38, b.y, 0.24, 0.85, bulletC, 4, 8, 0) }
        drawShip(g, flick)
    }

    override func hud() -> [Seg] {
        let t = nowSec()
        let s = Int(score)
        let m: Seg
        if mode == 1 {
            m = Seg(t: "NORMAL 🔫", c: HUDC)
        } else {
            m = Seg(t: "\(mode == 2 ? "DOUBLE" : "TRIPLE") \(max(0, Int((pwExpiry - t).rounded(.up))))s", c: mode == 2 ? YELLOW : RED)
        }
        return [Seg(t: " 👾  BEST:\(max(best, s)) | SCORE:\(s) | WAVE:\(wave) | WEAPON:", c: HUDC), m]
    }
}

// MARK: - Jump

let JUMP_SKINS = ["#00ff00", "#ff5f00", "#ffff00", "#af5fff"]

final class Jump: TermGame {
    private struct Plat { var x: Double; var y: Double; var a: Bool; var d: Int; var max: Int; var b: Int }
    private let best: Int
    private let BG = hex("#262626"), BORDER = hex("#af87ff"), GLOW = hex("#d787ff"), HUDC = hex("#ffd7ff"), WHITE = hex("#e5e5e5")
    private let CYAN = hex("#00afff"), YELLOW = hex("#ffff00"), GREEN = hex("#00ff00"), PURPLE = hex("#af5fff")
    private let jp = -0.65, maxFall = 0.65
    private let yellowProb = 6, purpleProb = 15
    private let player: Color
    private var px = 29.0
    private var py = 16.0
    private var vy = -0.65
    private var target = 29.0
    private var groundY = 18.0
    private var ground = true
    private var pl: [Plat] = [
        Plat(x: 6, y: 14, a: true, d: 1, max: -1, b: -1),
        Plat(x: 22, y: 10, a: true, d: -1, max: -1, b: -1),
        Plat(x: 38, y: 6, a: true, d: 1, max: -1, b: -1),
        Plat(x: 18, y: 2, a: true, d: 0, max: -1, b: -1),
    ]

    init(_ o: GameOpts) {
        best = o.best
        let idx = (Int(o.opts["skin"] ?? "") ?? 1) - 1
        player = hex(idx >= 0 && idx < JUMP_SKINS.count ? JUMP_SKINS[idx] : "#00ff00")
        super.init(58, 19)
    }

    override func tap(_ col: Int, _ side: Int) { target = max(3, min(Double(W - 3), Double(col))) }
    override func drag(_ dx: Double) { target = max(3, min(Double(W - 3), target + dx)) }

    override func tick() {
        if !started || over { return }
        px += (target - px) * 0.16
        vy = min(maxFall, vy + 0.026)
        py += vy
        if vy > 0 {
            if ground && py >= groundY {
                py = groundY; vy = jp
            } else {
                for i in 0..<pl.count {
                    let p = pl[i]
                    if p.a && py >= p.y && py - vy <= p.y && px + 1 >= p.x && px - 3 <= p.x + 9 {
                        py = p.y
                        if p.max == -2 {
                            vy = jp * 3
                        } else {
                            vy = jp
                            if p.max != -1 { pl[i].b -= 1; if pl[i].b <= 0 { pl[i].a = false } }
                        }
                        break
                    }
                }
            }
        }
        for i in 0..<pl.count where pl[i].a && pl[i].d != 0 {
            pl[i].x += Double(pl[i].d) * 0.09
            if pl[i].x < 2 { pl[i].x = 2; pl[i].d = 1 }
            if pl[i].x > Double(W - 11) { pl[i].x = Double(W - 11); pl[i].d = -1 }
        }
        if py < 7 {
            let shift = 7 - py
            py = 7; score += shift
            if ground { groundY += shift; if groundY > Double(H) { ground = false } }
            for i in 0..<pl.count {
                pl[i].y += shift
                if pl[i].y > Double(H - 1) {
                    pl[i].y -= 16; pl[i].x = Double(rnd(W - 12) + 2); pl[i].a = true; pl[i].d = rnd(3) - 1
                    if rnd(purpleProb) == 0 { pl[i].max = -2; pl[i].b = -1 }
                    else if rnd(yellowProb) == 0 { pl[i].max = 2; pl[i].b = 2 }
                    else { pl[i].max = -1; pl[i].b = -1 }
                }
            }
        }
        if py > Double(H) { over = true }
    }

    private func hero(_ g: Grid, _ y0: Double) {
        let x0 = px - 3
        g.rect(x0 + 0.9, y0 + 1.62, 1.0, 0.38, hex("#3a2a66"), 4, 0, 4)
        g.rect(x0 + 3.1, y0 + 1.62, 1.0, 0.38, hex("#3a2a66"), 4, 0, 4)
        g.rect(x0 + 0.4, y0 + 0.15, 4.2, 1.55, player, 12, 8, 0)
        g.rect(x0 + 0.9, y0 + 1.35, 3.2, 0.3, Color.black.opacity(0.35), 4, 0, 4)
        g.disc(x0 + 1.75, y0 + 0.72, 0.34, Color.white)
        g.disc(x0 + 3.25, y0 + 0.72, 0.34, Color.white)
        g.disc(x0 + 1.9, y0 + 0.74, 0.15, hex("#111111"))
        g.disc(x0 + 3.4, y0 + 0.74, 0.15, hex("#111111"))
    }

    override func draw(_ g: Grid) {
        g.themed("jump")
        g.scroll = score
        if !started {
            g.center(H / 2 - 2, "TAP TO JUMP START", WHITE, W)
            g.center(H / 2, "CONTROLS: TAP / SWIPE LEFT | RIGHT", HUDC, W)
            hero(g, Double(H - 3))
            return
        }
        if ground {
            g.rect(0, groundY, W, Double(H) + 1 - groundY, hex("#8a5a2b"), 0, 0, 4)
            g.rect(0, groundY, W, 0.5, hex("#4cc15a"), 3, 0, 0)
        }
        for p in pl where p.a {
            let c = p.max == -2 ? hex("#b06cff") : (p.max != -1 ? hex("#ffc83d") : hex("#59c95a"))
            g.rect(p.x - 1, p.y + 0.15, 10, 0.7, c, 8, 0, 0)
            g.rect(p.x - 0.8, p.y + 0.2, 9.6, 0.12, Color.white.opacity(0.5), 3, 0, 4)
        }
        hero(g, py - 1)
    }

    override func hud() -> [Seg] {
        let s = Int(score.rounded(.down))
        return [Seg(t: " BEST:\(max(best, s)) | SCORE:\(s)m | ZONE: \(s)m", c: HUDC)]
    }
}

// MARK: - Snake

final class Snake: TermGame {
    private struct Pt { var x: Int; var y: Int }
    private let best: Int
    private let vibrate: () -> Void
    private let BG = hex("#06140a"), GRID = hex("#0f2a16"), BORDER = hex("#55ff55"), HEAD = hex("#aaffaa")
    private let BODY = hex("#33dd55"), FOOD = hex("#ff3355"), HUDC = hex("#ccffcc"), WHITE = hex("#ffffff")
    private let gw = 29, gh = 19
    private var body = [Pt(x: 14, y: 10), Pt(x: 13, y: 10), Pt(x: 12, y: 10)]
    private var dx = 1, dy = 0
    private var nextDx = 1, nextDy = 0
    private var food = Pt(x: 20, y: 10)

    private let skin: Color
    init(_ o: GameOpts) { best = o.best; vibrate = o.vibrate; skin = charColorOf(o, "#2fd65a"); super.init(58, 19) }

    private func place() {
        repeat {
            food = Pt(x: rnd(gw) + 1, y: rnd(gh) + 1)
        } while body.contains(where: { $0.x == food.x && $0.y == food.y })
    }

    override func delay() -> Double { max(70, 160 - score * 4) }

    override func dir(_ nx: Int, _ ny: Int) {
        if nx != -dx || ny != -dy { nextDx = nx; nextDy = ny }
    }

    override func tick() {
        if !started || over { return }
        dx = nextDx; dy = nextDy
        let head = body[0]
        let h = Pt(x: head.x + dx, y: head.y + dy)
        if h.x < 1 || h.x > gw || h.y < 1 || h.y > gh || body.contains(where: { $0.x == h.x && $0.y == h.y }) {
            over = true
            vibrate()
            return
        }
        body.insert(h, at: 0)
        if h.x == food.x && h.y == food.y { score += 1; place() } else { body.removeLast() }
    }

    override func draw(_ g: Grid) {
        g.themed("snake")
        let t = nowSec()
        // alma
        let fx = Double((food.x - 1) * 2) + 1.0
        let fy = Double(food.y) + 0.5
        let pulse = 0.88 + 0.12 * sin(t * 6)
        g.disc(fx, fy, 0.78 * pulse, hex("#ff3355"), 8)
        g.disc(fx - 0.25, fy - 0.2, 0.16, Color.white.opacity(0.67))
        g.rect(fx - 0.06, Double(food.y) + 0.02, 0.12, 0.22, hex("#6b3a1e"), 1, 0, 4)
        g.ell(fx + 0.3, Double(food.y) + 0.14, 0.3, 0.1, hex("#4cd964"))
        // kígyó: összekötött, lekerekített szakaszok
        for i in stride(from: body.count - 1, through: 0, by: -1) {
            let p = body[i]
            let x = Double((p.x - 1) * 2)
            let c = i == 0 ? tlight(skin, 0.45) : (i % 2 == 0 ? skin : tdark(skin, 0.14))
            if i + 1 < body.count {
                let q = body[i + 1]
                let bx = Double(min(p.x, q.x))
                let by = Double(min(p.y, q.y))
                if p.y == q.y { g.rect((bx - 1) * 2 + 0.2, Double(p.y) + 0.12, 3.6, 0.76, c, 6, 0, 0) }
                else { g.rect(x + 0.2, by + 0.12, 1.6, 1.76, c, 6, 0, 0) }
            }
            g.rect(x + 0.06, Double(p.y) + 0.06, 1.88, 0.88, c, 9, i == 0 ? 8 : 0, 0)
        }
        let hd = body[0]
        let hx = Double((hd.x - 1) * 2) + 1.0
        let hy = Double(hd.y) + 0.5
        let ex1 = dx != 0 ? 0.25 * Double(dx) : 0.0
        let ey1 = dy != 0 ? 0.2 * Double(dy) : 0.0
        let sx = dy != 0 ? 0.45 : 0.0
        let sy = dx != 0 ? 0.2 : 0.0
        for k in [-1.0, 1.0] {
            g.disc(hx + ex1 + k * sx, hy + ey1 + k * sy, 0.26, Color.white)
            g.disc(hx + ex1 * 1.8 + k * sx, hy + ey1 * 1.8 + k * sy, 0.12, hex("#111111"))
        }
        if !started {
            g.center(5, "TAP TO START", WHITE, gw * 2)
            g.center(7, "JOYSTICK: IRÁNY", HUDC, gw * 2)
        }
    }

    override func hud() -> [Seg] { [Seg(t: " SCORE: \(Int(score))   BEST: \(max(best, Int(score)))", c: HUDC)] }
}

// MARK: - Memory

/// Választható pályaméretek: oszlop×sor (mindegyik páros lapszámú).
let MEMORY_SIZES = ["2x3", "3x4", "4x4", "4x5", "5x6", "6x6"]
let MEMORY_DEFAULT_SIZE = "4x4"
func memorySizeLabel(_ v: String) -> String { v.replacingOccurrences(of: "x", with: "×") }

/// Memória (párkereső). A lapokat a felület saját vásznon rajzolja (customBoard); W = oszlopok, H = sorok száma.
final class Memory: TermGame {
    private let best: Int
    let backColor: Color
    let cols: Int
    let rows: Int
    private let count: Int
    private let pairs: Int
    /// A pár sorszáma (0..<pairs) laponként.
    private let deck: [Int]
    /// Párhoz tartozó alakzat: minden játékban más, véletlen kiválasztás a 18-ból.
    private let kinds: [Int]
    private var shown: [Bool]
    private var done: [Bool]
    private var flip: [Double]
    private var opened: [Int] = []
    private var wait = 0
    private(set) var cursor = 0
    private var moves = 0

    init(_ o: GameOpts) {
        let v = MEMORY_SIZES.contains(o.opts["size"] ?? "") ? (o.opts["size"] ?? MEMORY_DEFAULT_SIZE) : MEMORY_DEFAULT_SIZE
        let p = v.split(separator: "x").compactMap { Int($0) }
        let c = p[0], r = p[1]
        let n = c * r
        best = o.best
        backColor = charColorOf(o, "#6a4bd6")
        cols = c
        rows = r
        count = n
        pairs = n / 2
        deck = (0..<(n / 2)).flatMap { [$0, $0] }.shuffled()
        kinds = Array((0..<MemoryShapes.count).shuffled().prefix(n / 2))
        shown = [Bool](repeating: false, count: n)
        done = [Bool](repeating: false, count: n)
        flip = [Double](repeating: 0, count: n)
        super.init(c, r)
    }

    override var customBoard: Bool { true }

    override var score: Double {
        get { Double(max(0, 100 - Int((16.0 / Double(pairs) * Double(moves)).rounded()))) }
        set { }
    }

    // --- a rajzoló által olvasott állapot ---
    func cardFlip(_ i: Int) -> Double { flip[i] }
    func cardShape(_ i: Int) -> Int { kinds[deck[i]] }
    func cardColor(_ i: Int) -> Int { deck[i] }
    func cardDone(_ i: Int) -> Bool { done[i] }

    private func flipCard(_ i: Int) {
        if i < 0 || i >= count { return }
        if wait != 0 || done[i] || shown[i] { return }
        shown[i] = true; opened.append(i)
        if opened.count == 2 {
            moves += 1
            let a = opened[0], b = opened[1]
            if deck[a] == deck[b] {
                done[a] = true; done[b] = true; opened = []
                if !done.contains(false) { over = true }
            } else {
                wait = 40
            }
        }
    }

    override func dir(_ dx: Int, _ dy: Int) {
        cursor = (((cursor / cols) + dy + rows) % rows) * cols + ((cursor % cols) + dx + cols) % cols
    }

    override func press() { flipCard(cursor) }

    override var usesTapAt: Bool { true }

    /// A felület kártya-koordinátát ad (oszlop, sor), nem rácscellát.
    override func tapAt(_ col: Int, _ row: Int) {
        if col >= 0 && col < cols && row >= 0 && row < rows { cursor = row * cols + col; flipCard(cursor) }
    }

    override func tick() {
        if wait != 0 {
            wait -= 1
            if wait == 0 { for i in opened { shown[i] = false }; opened = [] }
        }
        for i in 0..<count {
            let target: Double = (shown[i] || done[i]) ? 1 : 0
            let f = flip[i]
            flip[i] = f < target ? min(target, f + 0.13) : (f > target ? max(target, f - 0.13) : f)
        }
    }

    override func draw(_ g: Grid) {}

    override func hud() -> [Seg] {
        let hudc = hex("#ffd7ff")
        let s = Int(score)
        if !started { return [Seg(t: " Válassz méretet, majd koppints egy lapra!", c: hudc)] }
        return [Seg(t: " LÉPÉS: \(moves)   PONT: \(s)   BEST: \(max(best, s))", c: hudc)]
    }
}
