import SwiftUI
import UIKit

// MARK: - Színsegédek

func rgbaOf(_ c: Color) -> (Double, Double, Double, Double) {
    var r: CGFloat = 0, g: CGFloat = 0, b: CGFloat = 0, a: CGFloat = 0
    UIColor(c).getRed(&r, green: &g, blue: &b, alpha: &a)
    return (Double(r), Double(g), Double(b), Double(a))
}

func tmix(_ c: Color, _ target: Color, _ f: Double) -> Color {
    let k = max(0, min(1, f))
    let a = rgbaOf(c), b = rgbaOf(target)
    return Color(.sRGB, red: a.0 + (b.0 - a.0) * k, green: a.1 + (b.1 - a.1) * k, blue: a.2 + (b.2 - a.2) * k, opacity: a.3)
}

func tlight(_ c: Color, _ f: Double) -> Color { tmix(c, .white, f) }
func tdark(_ c: Color, _ f: Double) -> Color { tmix(c, .black, f) }

private func wrapD(_ v: Double, _ m: Double) -> Double {
    let r = v.truncatingRemainder(dividingBy: m)
    return r < 0 ? r + m : r
}

private func borderColor(_ theme: String) -> Color {
    switch theme {
    case "bird": return hex("#ffc857")
    case "dino": return hex("#e59a4b")
    case "pong": return hex("#ff4fd8")
    case "space": return hex("#af87ff")
    case "jump": return hex("#7fd1ff")
    case "snake": return hex("#55ff55")
    default: return hex("#af87ff")
    }
}

private func vgrad(_ c: inout GraphicsContext, _ l: Double, _ t: Double, _ r: Double, _ b: Double, _ top: Color, _ bot: Color) {
    c.fill(Path(CGRect(x: l, y: t, width: r - l, height: b - t)),
           with: .linearGradient(Gradient(colors: [top, bot]), startPoint: CGPoint(x: 0, y: t), endPoint: CGPoint(x: 0, y: b)))
}

private func glowDisc(_ c: inout GraphicsContext, _ cx: Double, _ cy: Double, _ r: Double, _ color: Color, _ a: Double) {
    c.fill(Path(ellipseIn: CGRect(x: cx - r, y: cy - r, width: 2 * r, height: 2 * r)),
           with: .radialGradient(Gradient(colors: [color.opacity(a), color.opacity(0)]), center: CGPoint(x: cx, y: cy), startRadius: 0, endRadius: r))
}

private func cloud(_ c: inout GraphicsContext, _ cx: Double, _ cy: Double, _ s: Double, _ a: Double, _ color: Color = .white) {
    let col = color.opacity(a)
    c.fill(Path(ellipseIn: CGRect(x: cx - 34 * s, y: cy - 6 * s, width: 68 * s, height: 18 * s)), with: .color(col))
    c.fill(Path(ellipseIn: CGRect(x: cx - 20 * s, y: cy - 18 * s, width: 28 * s, height: 26 * s)), with: .color(col))
    c.fill(Path(ellipseIn: CGRect(x: cx - 4 * s, y: cy - 24 * s, width: 28 * s, height: 30 * s)), with: .color(col))
}

private func starDot(_ c: inout GraphicsContext, _ x: Double, _ y: Double, _ r: Double, _ a: Double) {
    c.fill(Path(ellipseIn: CGRect(x: x - r, y: y - r, width: 2 * r, height: 2 * r)), with: .color(Color.white.opacity(a)))
}

private func innerRect(_ g: Grid) -> (Double, Double, Double, Double) {
    (CW, CH, Double(g.cols - 1) * CW, Double(g.rows - 1) * CH)
}

// MARK: - Háttér

func drawBackdrop(_ ctx: inout GraphicsContext, _ g: Grid, _ t: Double) {
    let fw = Double(g.cols) * CW, fh = Double(g.rows) * CH
    ctx.fill(Path(CGRect(x: 0, y: 0, width: fw, height: fh)), with: .color(hex("#060310")))
    let (l, tp, r, b) = innerRect(g)
    let w = r - l, h = b - tp
    var c = ctx
    c.clip(to: Path(roundedRect: CGRect(x: l, y: tp, width: w, height: h), cornerRadius: 14))
    let sc = g.scroll
    switch g.theme {
    case "bird":
        let top = g.tint ?? hex("#3b8be8")
        vgrad(&c, l, tp, r, b, top, tlight(top, 0.62))
        glowDisc(&c, l + w * 0.82, tp + h * 0.2, h * 0.3, hex("#fff3b0"), 0.55)
        c.fill(Path(ellipseIn: CGRect(x: l + w * 0.82 - h * 0.07, y: tp + h * 0.2 - h * 0.07, width: h * 0.14, height: h * 0.14)), with: .color(hex("#fff6c8")))
        for i in 0..<5 {
            let sp = 0.35 + 0.18 * Double(i % 3)
            let cx = l + wrapD(Double(i) * w * 0.31 - sc * CW * sp + 40, w + 160) - 80
            cloud(&c, cx, tp + h * (0.10 + 0.13 * Double(i % 3)) + 6 * sin(t * 0.6 + Double(i)), 0.8 + 0.25 * Double(i % 3), 0.85)
        }
        for layer in 0...1 {
            var path = Path()
            path.move(to: CGPoint(x: l, y: b))
            var x = 0.0
            while x <= w + 12 {
                let yy = b - h * (0.09 + 0.05 * Double(layer)) - sin((x + sc * CW * (0.3 + 0.2 * Double(layer))) / (60 + 45 * Double(layer))) * h * 0.035
                path.addLine(to: CGPoint(x: l + x, y: yy))
                x += 12
            }
            path.addLine(to: CGPoint(x: r, y: b))
            path.closeSubpath()
            c.fill(path, with: .color(layer == 0 ? hex("#3fa55a") : hex("#2d8a48")))
        }
    case "dino":
        vgrad(&c, l, tp, r, b, hex("#ff8f5a"), hex("#ffe6b5"))
        glowDisc(&c, l + w * 0.7, tp + h * 0.5, h * 0.42, hex("#ff6a3a"), 0.5)
        c.fill(Path(ellipseIn: CGRect(x: l + w * 0.7 - h * 0.17, y: tp + h * 0.5 - h * 0.17, width: h * 0.34, height: h * 0.34)), with: .color(hex("#ff5b2e")))
        for layer in 0...1 {
            var path = Path()
            path.move(to: CGPoint(x: l, y: b))
            let per = 150 + 90 * Double(layer)
            var x = 0.0
            while x <= w + 20 {
                let ph = wrapD(x + sc * CW * (0.12 + 0.12 * Double(layer)), per) / per
                let tri = 1 - abs(ph * 2 - 1)
                path.addLine(to: CGPoint(x: l + x, y: b - h * (0.22 + 0.05 * Double(layer)) - tri * h * (0.18 - 0.05 * Double(layer))))
                x += 20
            }
            path.addLine(to: CGPoint(x: r, y: b))
            path.closeSubpath()
            c.fill(path, with: .color((layer == 0 ? hex("#d9805a") : hex("#b8654d")).opacity(0.55 + 0.15 * Double(layer))))
        }
        for i in 0..<3 {
            let cx = l + wrapD(Double(i) * w * 0.4 - sc * CW * 0.15, w + 160) - 80
            cloud(&c, cx, tp + h * (0.1 + 0.1 * Double(i)), 0.9, 0.55, hex("#fff1dd"))
        }
    case "pong":
        let hy = tp + h * 0.62
        vgrad(&c, l, tp, r, hy, hex("#10002a"), hex("#3a0a66"))
        vgrad(&c, l, hy, r, b, hex("#2b0850"), hex("#10002a"))
        for i in 0..<26 {
            starDot(&c, l + Double((i * 53) % 100) / 100 * w, tp + Double((i * 31) % 62) / 100 * h, 1 + Double(i % 3) * 0.5, 0.4 + 0.4 * abs(sin(t + Double(i))))
        }
        var sun = c
        sun.clip(to: Path(CGRect(x: l, y: tp, width: w, height: hy - tp)))
        let sr = h * 0.2
        sun.fill(Path(ellipseIn: CGRect(x: l + w / 2 - sr, y: hy - sr, width: 2 * sr, height: 2 * sr)),
                 with: .linearGradient(Gradient(colors: [hex("#ff3ea5"), hex("#ffb347")]), startPoint: CGPoint(x: 0, y: hy - sr), endPoint: CGPoint(x: 0, y: hy)))
        let lineC = hex("#ff4fd8").opacity(0.55)
        for k in -9...9 {
            var pth = Path()
            pth.move(to: CGPoint(x: l + w / 2 + Double(k) * w * 0.05, y: hy))
            pth.addLine(to: CGPoint(x: l + w / 2 + Double(k) * w * 0.3, y: b))
            c.stroke(pth, with: .color(lineC), lineWidth: 1.6)
        }
        for j in 0...8 {
            let z = (Double(j) + (t * 0.5).truncatingRemainder(dividingBy: 1)) / 9
            let y = hy + (b - hy) * z * z
            var pth = Path()
            pth.move(to: CGPoint(x: l, y: y)); pth.addLine(to: CGPoint(x: r, y: y))
            c.stroke(pth, with: .color(lineC), lineWidth: 1.6)
        }
        var hl = Path()
        hl.move(to: CGPoint(x: l, y: hy)); hl.addLine(to: CGPoint(x: r, y: hy))
        c.stroke(hl, with: .color(hex("#ff9bea").opacity(0.9)), lineWidth: 1.6)
    case "space":
        vgrad(&c, l, tp, r, b, hex("#04010c"), hex("#170636"))
        glowDisc(&c, l + w * 0.2, tp + h * 0.3, w * 0.5, hex("#4a1fb0"), 0.35)
        glowDisc(&c, l + w * 0.85, tp + h * 0.7, w * 0.5, hex("#1f5fb0"), 0.3)
        for i in 0..<70 {
            let x = l + Double((i * 73) % 100) / 100 * w
            let base = Double((i * 37) % 100) / 100 * h
            let sp = 6 + Double(i % 5) * 9
            let y = tp + wrapD(base + t * sp, h)
            starDot(&c, x, y, 0.7 + Double(i % 3) * 0.5, 0.35 + 0.55 * abs(sin(t * 1.5 + Double(i))))
        }
    case "jump":
        vgrad(&c, l, tp, r, b, hex("#58b8ff"), hex("#e0f7ff"))
        for i in 0..<6 {
            let cx = l + wrapD(Double((i * 47) % 100) / 100 * w + t * (6 + Double(i) * 2), w + 140) - 70
            let cy = tp + wrapD(Double((i * 29) % 100) / 100 * h + sc * CH * 0.35, h + 60) - 30
            cloud(&c, cx, cy, 0.7 + 0.2 * Double(i % 3), 0.8)
        }
    case "snake":
        vgrad(&c, l, tp, r, b, hex("#0a2412"), hex("#071a0d"))
        let tw = 2 * CW, th = CH
        var ty = 0
        while tp + Double(ty) * th < b {
            var tx = 0
            while l + Double(tx) * tw < r {
                if (tx + ty) % 2 == 0 {
                    c.fill(Path(CGRect(x: l + Double(tx) * tw, y: tp + Double(ty) * th, width: tw, height: th)), with: .color(hex("#0f3319")))
                }
                tx += 1
            }
            ty += 1
        }
    default:
        vgrad(&c, l, tp, r, b, hex("#1a0233"), hex("#0e011c"))
    }
}

/// Vignetta és keret a rács (és a sprite-ok) fölött.
func drawThemeFinish(_ ctx: inout GraphicsContext, _ g: Grid) {
    let (l, tp, r, b) = innerRect(g)
    let w = r - l, h = b - tp
    var c = ctx
    c.clip(to: Path(roundedRect: CGRect(x: l, y: tp, width: w, height: h), cornerRadius: 14))
    c.fill(Path(CGRect(x: l, y: tp, width: w, height: h)),
           with: .radialGradient(Gradient(stops: [.init(color: Color.black.opacity(0), location: 0), .init(color: Color.black.opacity(0), location: 0.55), .init(color: Color.black.opacity(0.4), location: 1)]),
                                 center: CGPoint(x: l + w / 2, y: tp + h / 2), startRadius: 0, endRadius: max(w, h) * 0.7))
    let bc = borderColor(g.theme)
    ctx.stroke(Path(roundedRect: CGRect(x: l - 2, y: tp - 2, width: w + 4, height: h + 4), cornerRadius: 16), with: .color(bc.opacity(0.12)), lineWidth: 9)
    ctx.stroke(Path(roundedRect: CGRect(x: l, y: tp, width: w, height: h), cornerRadius: 14), with: .color(bc), lineWidth: 3.5)
}

// MARK: - Sprite-ok

func drawShapes(_ ctx: inout GraphicsContext, _ g: Grid) {
    let (l, tp, r, b) = innerRect(g)
    var c = ctx
    c.clip(to: Path(CGRect(x: l, y: tp, width: r - l, height: b - tp)))
    for s in g.shapes {
        let f = s.f
        switch s.kind {
        case 0, 1, 4:
            let x = (f[0] + 1) * CW, y = f[1] * CH, ww = f[2] * CW, hh = f[3] * CH, rad = f[4]
            if s.glow > 0 {
                for i in 1...3 {
                    let e = s.glow * Double(i) / 3
                    c.fill(Path(roundedRect: CGRect(x: x - e, y: y - e, width: ww + 2 * e, height: hh + 2 * e), cornerRadius: rad + e), with: .color(s.color.opacity(0.10)))
                }
            }
            let path = Path(roundedRect: CGRect(x: x, y: y, width: ww, height: hh), cornerRadius: rad)
            if s.kind == 0 {
                c.fill(path, with: .linearGradient(Gradient(colors: [tlight(s.color, 0.3), tdark(s.color, 0.28)]), startPoint: CGPoint(x: 0, y: y), endPoint: CGPoint(x: 0, y: y + hh)))
            } else if s.kind == 1 {
                c.fill(path, with: .linearGradient(
                    Gradient(stops: [.init(color: tdark(s.color, 0.3), location: 0), .init(color: tlight(s.color, 0.25), location: 0.35), .init(color: tdark(s.color, 0.38), location: 1)]),
                    startPoint: CGPoint(x: x, y: 0), endPoint: CGPoint(x: x + ww, y: 0)))
            } else {
                c.fill(path, with: .color(s.color))
            }
        case 2:
            let cx = (f[0] + 1) * CW, cy = f[1] * CH, rx = f[2] * CW, ry = f[3] * CH
            if s.glow > 0 {
                for i in 1...3 {
                    let e = s.glow * Double(i) / 3
                    c.fill(Path(ellipseIn: CGRect(x: cx - rx - e, y: cy - ry - e, width: 2 * (rx + e), height: 2 * (ry + e))), with: .color(s.color.opacity(0.12)))
                }
            }
            c.fill(Path(ellipseIn: CGRect(x: cx - rx, y: cy - ry, width: 2 * rx, height: 2 * ry)),
                   with: .radialGradient(Gradient(colors: [tlight(s.color, 0.45), tdark(s.color, 0.25)]),
                                         center: CGPoint(x: cx - rx * 0.3, y: cy - ry * 0.4), startRadius: 0, endRadius: max(rx, ry) * 1.5))
        default:
            var path = Path()
            path.move(to: CGPoint(x: (f[0] + 1) * CW, y: f[1] * CH))
            path.addLine(to: CGPoint(x: (f[2] + 1) * CW, y: f[3] * CH))
            path.addLine(to: CGPoint(x: (f[4] + 1) * CW, y: f[5] * CH))
            path.closeSubpath()
            c.fill(path, with: .color(s.color))
        }
    }
}
