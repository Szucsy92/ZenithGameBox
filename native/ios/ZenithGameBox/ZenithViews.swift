import SwiftUI
import UIKit

enum Z {
    static let bg = hex("#060410")
    static let fg = hex("#f4effe")
    static let card = hex("#110b1f")
    static let primary = hex("#ad8dfd")
    static let secondary = hex("#211b30")
    static let mutedFg = hex("#918aab")
    static let border = hex("#352c4e")
    static let dino = hex("#b98cff")
}

// MARK: - Gombok fénye (9 mp-es ciklus: lila → narancs → zöld → sárga)

private let glowKeys: [((Double, Double, Double), Double)] = [
    ((0xad, 0x8d, 0xfd), 1), ((0xff, 0x66, 0x00), 0.33), ((0x5d, 0xfd, 0x6d), 1), ((0xff, 0xff, 0x11), 0.33), ((0xad, 0x8d, 0xfd), 1),
]

private func glowAt(_ p: Double) -> (Color, Double) {
    let s = min(max(p, 0), 0.9999) * 4
    let i = Int(s)
    let t0 = s - Double(i)
    let t = t0 * t0 * (3 - 2 * t0)
    let a = glowKeys[i], b = glowKeys[i + 1]
    let r = a.0.0 + (b.0.0 - a.0.0) * t
    let g = a.0.1 + (b.0.1 - a.0.1) * t
    let bl = a.0.2 + (b.0.2 - a.0.2) * t
    return (Color(.sRGB, red: r / 255, green: g / 255, blue: bl / 255, opacity: 1), a.1 + (b.1 - a.1) * t)
}

// MARK: - Vezérlők

final class TouchState {
    var started = false
    var sx = 0.0, sy = 0.0, lastX = 0.0
    var dir = ""
    var maxD = 0.0
    var task: Task<Void, Never>?
}

struct TouchControl: View {
    let side: Int
    let repeatOn: Bool
    var onTap: ((Int) -> Void)?
    var onRelease: ((Int) -> Void)?
    var onDrag: ((Double) -> Void)?
    var onStick: ((Int, Int) -> Void)?
    var onPress: (() -> Void)?

    @State private var knob = CGSize.zero
    @State private var active = false
    @State private var ts = TouchState()

    private let reach = 22.0
    private let step = 12.0

    private var enabled: Bool { onTap != nil || onStick != nil || onPress != nil }

    private func stopRepeat() { ts.task?.cancel(); ts.task = nil }

    private func startRepeat(_ dx: Int, _ dy: Int) {
        stopRepeat()
        if !repeatOn { return }
        let cb = onStick
        ts.task = Task {
            try? await Task.sleep(nanoseconds: 380_000_000)
            while !Task.isCancelled {
                await MainActor.run { cb?(dx, dy) }
                try? await Task.sleep(nanoseconds: 160_000_000)
            }
        }
    }

    private func changed(_ v: DragGesture.Value) {
        if !enabled { return }
        if !ts.started {
            ts.started = true
            ts.sx = v.startLocation.x; ts.sy = v.startLocation.y; ts.lastX = v.startLocation.x
            ts.dir = ""; ts.maxD = 0
            active = true
            knob = .zero
            onTap?(side)
        }
        let px = v.location.x
        if px != ts.lastX { onDrag?(px - ts.lastX); ts.lastX = px }
        let x = v.location.x - ts.sx
        let y = v.location.y - ts.sy
        let d = hypot(x, y)
        ts.maxD = max(ts.maxD, d)
        let k = d > reach ? reach / d : 1
        knob = CGSize(width: x * k, height: y * k)
        if onStick != nil {
            var nd = ts.dir
            if d >= step {
                nd = abs(x) > abs(y) ? (x > 0 ? "R" : "L") : (y > 0 ? "D" : "U")
            } else if d < step / 2 {
                nd = ""
            }
            if nd != ts.dir {
                if !nd.isEmpty {
                    let dx = nd == "R" ? 1 : (nd == "L" ? -1 : 0)
                    let dy = nd == "D" ? 1 : (nd == "U" ? -1 : 0)
                    onStick?(dx, dy)
                    startRepeat(dx, dy)
                } else {
                    stopRepeat()
                }
            }
            ts.dir = nd
        }
    }

    private func ended() {
        if !ts.started { return }
        ts.started = false
        stopRepeat()
        active = false
        knob = .zero
        onRelease?(side)
        if ts.maxD < step { onPress?() }
    }

    var body: some View {
        let dist = min(reach, hypot(knob.width, knob.height))
        let pull = dist / reach
        let angle = dist > 0.4 ? atan2(knob.height, knob.width) * 180 / .pi : 0
        TimelineView(.animation) { tl in
            let p = (tl.date.timeIntervalSinceReferenceDate / 9).truncatingRemainder(dividingBy: 1)
            let (gc, gs) = glowAt(p)
            ZStack {
                Circle().fill(Z.secondary)
                Circle().strokeBorder(Z.primary, lineWidth: 3)
                Circle()
                    .fill(RadialGradient(colors: [gc.opacity(0.35), gc.opacity(0.85 * gs)], center: .center, startRadius: 5, endRadius: 22))
                    .frame(width: 44, height: 44)
                    .overlay(Circle().stroke(gc.opacity(0.6 + 0.4 * gs), lineWidth: 1))
                    .shadow(color: gc.opacity(0.7), radius: active ? 9 : 5)
                    .scaleEffect(x: 1 + 0.06 * pull, y: 1 - 0.05 * pull)
                    .rotationEffect(.degrees(angle))
                    .offset(knob)
                    .animation(active ? Animation.easeOut(duration: 0.09) : Animation.spring(response: 0.45, dampingFraction: 0.45), value: knob)
            }
            .frame(width: 92, height: 92)
            .shadow(color: gc.opacity(0.5 * gs), radius: 10 + 14 * gs)
        }
        .frame(width: 92, height: 92)
        .opacity(enabled ? 1 : 0.65)
        .contentShape(Circle())
        .gesture(DragGesture(minimumDistance: 0).onChanged { changed($0) }.onEnded { _ in ended() })
        .accessibilityLabel(side < 0 ? "Bal érintőgomb" : "Jobb érintőgomb")
    }
}

struct ConsoleControls: View {
    var onMenu: (() -> Void)? = nil
    var over: Bool = false
    var repeatOn: Bool = false
    var onTap: ((Int) -> Void)? = nil
    var onRelease: ((Int) -> Void)? = nil
    var onDrag: ((Double) -> Void)? = nil
    var onStick: ((Int, Int) -> Void)? = nil
    var onPress: (() -> Void)? = nil

    var body: some View {
        HStack(spacing: 8) {
            TouchControl(side: -1, repeatOn: repeatOn, onTap: onTap, onRelease: onRelease, onDrag: onDrag, onStick: onStick, onPress: onPress)
            VStack(spacing: 3) {
                Text(over ? "GAME OVER" : " ")
                    .font(.system(size: 10, weight: .bold, design: .monospaced))
                    .foregroundColor(Z.fg)
                    .lineLimit(1)
                    .frame(minHeight: 16)
                Button(action: { onMenu?() }) {
                    Text("MENÜ")
                        .font(.system(size: 11, weight: .medium, design: .monospaced))
                        .foregroundColor(Z.mutedFg)
                        .padding(.horizontal, 8).padding(.vertical, 8)
                }
                .disabled(onMenu == nil)
                .opacity(onMenu == nil ? 0.5 : 1)
            }
            .frame(maxWidth: .infinity)
            TouchControl(side: 1, repeatOn: repeatOn, onTap: onTap, onRelease: onRelease, onDrag: onDrag, onStick: onStick, onPress: onPress)
        }
        .padding(.top, 20).padding(.horizontal, 4).padding(.bottom, 4)
    }
}

/// Fekvő mód: a két kerek gomb a képernyő két oldalán, alattuk a MENÜ és a GAME OVER felirat.
struct ConsoleControlsSide: View {
    var onMenu: (() -> Void)? = nil
    var over: Bool = false
    var repeatOn: Bool = false
    var onTap: ((Int) -> Void)? = nil
    var onRelease: ((Int) -> Void)? = nil
    var onDrag: ((Double) -> Void)? = nil
    var onStick: ((Int, Int) -> Void)? = nil
    var onPress: (() -> Void)? = nil

    var body: some View {
        HStack(spacing: 0) {
            VStack(spacing: 10) {
                TouchControl(side: -1, repeatOn: repeatOn, onTap: onTap, onRelease: onRelease, onDrag: onDrag, onStick: onStick, onPress: onPress)
                Button(action: { onMenu?() }) {
                    Text("MENÜ")
                        .font(.system(size: 11, weight: .medium, design: .monospaced))
                        .foregroundColor(Z.mutedFg)
                        .padding(.horizontal, 8).padding(.vertical, 8)
                }
                .disabled(onMenu == nil)
                .opacity(onMenu == nil ? 0.5 : 1)
            }
            Spacer(minLength: 0)
            VStack(spacing: 10) {
                TouchControl(side: 1, repeatOn: repeatOn, onTap: onTap, onRelease: onRelease, onDrag: onDrag, onStick: onStick, onPress: onPress)
                Text(over ? "GAME OVER" : " ")
                    .font(.system(size: 10, weight: .bold, design: .monospaced))
                    .foregroundColor(Z.fg)
                    .lineLimit(1)
                    .frame(minHeight: 34)
            }
        }
        .padding(.horizontal, 4)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }
}

/// Fekvő módban a képernyő két oldalán a gombok számára fenntartott szélesség.
let SIDE_W: Double = 104

// MARK: - Menü

private struct FramesKey: PreferenceKey {
    static var defaultValue: [Int: CGRect] = [:]
    static func reduce(value: inout [Int: CGRect], nextValue: () -> [Int: CGRect]) {
        value.merge(nextValue()) { $1 }
    }
}

final class MenuTouch { var moved = false }

struct GameMenu: View {
    @Binding var cursor: Int
    let best: [Int]
    var compact: Bool = false
    let onPick: (Int) -> Void
    @State private var frames: [Int: CGRect] = [:]
    @State private var touch = MenuTouch()

    private func idxAt(_ p: CGPoint) -> Int? {
        for (i, r) in frames where r.contains(p) { return i }
        return nil
    }

    var body: some View {
        ZStack {
            Image("zenith_start")
                .interpolation(.none)
                .resizable()
                .scaledToFill()
                .opacity(0.75)
            VStack(spacing: compact ? 4 : 6) {
                ForEach(GAMES.indices, id: \.self) { i in
                    let sel = i == cursor
                    HStack {
                        Text("\(i + 1)) " + GAMES[i].name.replacingOccurrences(of: "ZENITH ", with: ""))
                            .font(.system(size: compact ? (sel ? 14 : 12) : (sel ? 15 : 13), weight: .medium, design: .monospaced))
                            .foregroundColor(inkOf(GAMES[i].id))
                        Spacer(minLength: 4)
                        Text("BEST \(best.indices.contains(i) ? best[i] : 0)")
                            .font(.system(size: 10, design: .monospaced))
                            .foregroundColor(Z.mutedFg)
                    }
                    .padding(.horizontal, 12).padding(.vertical, compact ? 4 : 8)
                    .frame(minHeight: compact ? (sel ? 34 : 28) : (sel ? 44 : 34))
                    .background(Z.bg.opacity(0.88))
                    .clipShape(RoundedRectangle(cornerRadius: 8))
                    .overlay(RoundedRectangle(cornerRadius: 8).stroke(sel ? Z.dino : Z.border, lineWidth: 2))
                    .shadow(color: sel ? Z.dino.opacity(0.6) : .clear, radius: 8)
                    .scaleEffect(sel ? 1.1 : 1)
                    .zIndex(sel ? 1 : 0)
                    .animation(.easeOut(duration: 0.18), value: cursor)
                    .background(GeometryReader { gp in
                        Color.clear.preference(key: FramesKey.self, value: [i: gp.frame(in: .named("menu"))])
                    })
                }
            }
            .padding(.horizontal, compact ? 60 : 30).padding(.vertical, compact ? 8 : 18)
        }
        .frame(maxWidth: .infinity, maxHeight: compact ? CGFloat.infinity : nil)
        .aspectRatio(compact ? nil : CGFloat(3.0 / 4.0), contentMode: .fit)
        .clipped()
        .coordinateSpace(name: "menu")
        .onPreferenceChange(FramesKey.self) { frames = $0 }
        .contentShape(Rectangle())
        .gesture(
            DragGesture(minimumDistance: 0, coordinateSpace: .named("menu"))
                .onChanged { v in
                    if abs(v.translation.height) > 12 { touch.moved = true }
                    if let i = idxAt(v.location) { cursor = i }
                }
                .onEnded { v in
                    if !touch.moved, let i = idxAt(v.location) { onPick(i) }
                    touch.moved = false
                }
        )
    }
}

// MARK: - Játékfelület

enum Phase { case setup, play, over }

final class GameRunner {
    let def: GameDef
    var game: TermGame?
    var grid = Grid(60, 21)
    var phase: Phase = .setup
    var opts: [String: String] = [:]
    var hud: [Seg] = []
    var aspect = 60.0 * CW / (21.0 * CH)
    var onPhase: ((Phase) -> Void)?
    var canvasW = 0.0
    private var best = 0
    private var lastT = 0.0, acc = 0.0, overAt = 0.0
    var gestureOpen = false
    private var touching = false
    private var lastCol = 0.0

    init(def: GameDef) {
        self.def = def
        for d in def.options {
            let stored = UserDefaults.standard.string(forKey: "zenith_\(def.id)_\(d.key)") ?? ""
            opts[d.key] = stored.isEmpty ? (d.choices.first?.value ?? "") : stored
        }
        makeGame()
    }

    /// A rekord kulcsa: a memóriánál pályaméretenként külön (a 4×4 a régi kulcsot használja tovább).
    private var bestKey: String {
        if def.id != "memory" { return def.id }
        let size = opts["size"] ?? ""
        return (size.isEmpty || size == MEMORY_DEFAULT_SIZE || !MEMORY_SIZES.contains(size)) ? def.id : "memory_\(size)"
    }

    private func notify() {
        let p = phase
        DispatchQueue.main.async { self.onPhase?(p) }
    }

    func makeGame() {
        best = UserDefaults.standard.integer(forKey: "zenith_\(bestKey)_hs")
        let gm = def.make(GameOpts(best: best, opts: opts, vibrate: {
            UIImpactFeedbackGenerator(style: .heavy).impactOccurred()
        }))
        if phase == .play { gm.start() }
        game = gm
        grid = Grid(gm.W + 2, gm.H + 2)
        aspect = Double((gm.W + 2)) * CW / (Double(gm.H + 2) * CH)
        acc = 0; lastT = 0; overAt = 0
    }

    func setOpt(_ k: String, _ v: String) {
        UserDefaults.standard.set(v, forKey: "zenith_\(def.id)_\(k)")
        opts[k] = v
        makeGame()
    }

    func restart() {
        phase = .play
        makeGame()
        notify()
    }

    func advance(_ now: Double) {
        guard let gm = game else { return }
        if lastT == 0 { lastT = now; return }
        acc += min(200, (now - lastT) * 1000)
        lastT = now
        var d = gm.delay()
        while acc >= d { acc -= d; gm.tick(); d = gm.delay() }
        if gm.over && phase == .play {
            if overAt == 0 {
                overAt = now
                let sc = Int(gm.score)
                if sc > best { UserDefaults.standard.set(sc, forKey: "zenith_\(bestKey)_hs") }
            } else if (now - overAt) * 1000 > 800 {
                phase = .over
                notify()
            }
        }
        gm.draw(grid)
        hud = gm.hud()
    }

    // Memória: kártyára koppintás (oszlop, sor) és pályaméret-váltás
    func memoryTap(_ c: Int, _ r: Int) {
        guard let gm = game as? Memory else { return }
        if phase == .over || gm.over { restart(); return }
        if c < 0 || c >= gm.cols || r < 0 || r >= gm.rows { return }
        if phase == .setup { phase = .play; gm.start(); notify() }
        gm.tapAt(c, r)
    }

    func setSize(_ v: String) {
        if opts["size"] == v { return }
        phase = .setup
        setOpt("size", v)
        notify()
    }

    // Vászon-érintés
    func canvasDown(_ x: Double, _ y: Double, _ w: Double, _ h: Double) {
        guard let gm = game, w > 0, h > 0 else { return }
        if phase == .over { restart(); return }
        if phase == .setup { phase = .play; gm.start(); notify(); return }
        let cols = Double(gm.W + 2)
        lastCol = x / w * cols - 1
        touching = true
        let side = x < w / 2 ? -1 : 1
        if gm.usesTapAt {
            gm.tapAt(Int(lastCol.rounded(.down)), Int((y / h * Double(gm.H + 2)).rounded(.down)))
        } else {
            gm.tap(Int(lastCol.rounded(.down)), side)
        }
    }

    func canvasMove(_ x: Double, _ w: Double) {
        guard let gm = game, touching, phase == .play, w > 0 else { return }
        let col = x / w * Double(gm.W + 2) - 1
        let dx = col - lastCol
        if abs(dx) >= 1 { gm.drag(dx); lastCol = col }
    }

    func canvasUp() { touching = false }

    // Érintőgombok
    func controlTap(_ side: Int) {
        guard let gm = game else { return }
        if phase == .over || (gm.over && def.id != "flipper") { restart(); return }
        if phase == .setup {
            phase = .play; gm.start(); notify()
            if def.id == "flipper" { return }
        }
        gm.tap(Int((Double(gm.W) * (side < 0 ? 0.25 : 0.75)).rounded(.down)), side)
        gm.hold(side, true)
    }

    func controlRelease(_ side: Int) {
        game?.hold(side, false)
    }

    // Flipper: a tábla bal / jobb fele tartható gomb
    func flipHold(_ side: Int, _ down: Bool) {
        guard let gm = game else { return }
        if !down { gm.hold(side, false); return }
        if phase == .over { restart(); return }
        if phase == .setup { phase = .play; gm.start(); notify(); return }
        gm.hold(side, true)
    }

    func controlDrag(_ dx: Double) {
        guard let gm = game, canvasW > 0, phase == .play, !gm.over else { return }
        gm.drag(dx * Double(gm.W + 2) / canvasW)
    }

    func stick(_ dx: Int, _ dy: Int) {
        if let gm = game, phase == .play, !gm.over { gm.dir(dx, dy) }
    }

    func press() {
        if let gm = game, phase == .play, !gm.over { gm.press() }
    }
}

struct PlayerView: View {
    let def: GameDef
    let screenW: Double
    let landscape: Bool
    let onExit: () -> Void
    @State private var runner: GameRunner
    @State private var phase: Phase = .setup
    @State private var opts: [String: String] = [:]

    init(def: GameDef, screenW: Double, landscape: Bool, onExit: @escaping () -> Void) {
        self.def = def
        self.screenW = screenW
        self.landscape = landscape
        self.onExit = onExit
        let r = GameRunner(def: def)
        _runner = State(initialValue: r)
        _opts = State(initialValue: r.opts)
    }

    private func hudText(_ segs: [Seg]) -> Text {
        segs.reduce(Text("")) { acc, s in
            acc + Text(s.t).foregroundColor(s.c ?? Z.fg)
        }
    }

    var body: some View {
        let screen = AnyView(def.id == "memory" ? AnyView(memoryScreen) : (def.id == "flipper" ? AnyView(flipperScreen) : AnyView(standardScreen)))
        Group {
            if landscape {
                ZStack {
                    screen.padding(.horizontal, SIDE_W)
                    ConsoleControlsSide(
                        onMenu: onExit,
                        over: phase == .over,
                        onTap: { runner.controlTap($0) },
                        onRelease: { runner.controlRelease($0) },
                        onDrag: { runner.controlDrag($0) },
                        onStick: { runner.stick($0, $1) },
                        onPress: { runner.press() }
                    )
                }
            } else {
                VStack(spacing: 0) {
                    screen
                    ConsoleControls(
                        onMenu: onExit,
                        over: phase == .over,
                        onTap: { runner.controlTap($0) },
                        onRelease: { runner.controlRelease($0) },
                        onDrag: { runner.controlDrag($0) },
                        onStick: { runner.stick($0, $1) },
                        onPress: { runner.press() }
                    )
                }
            }
        }
        .onAppear { runner.onPhase = { phase = $0 } }
    }

    private var memoryScreen: some View {
            TimelineView(.animation) { tl in
                let now = tl.date.timeIntervalSinceReferenceDate
                let _ = runner.advance(now)
                VStack(alignment: .leading, spacing: 0) {
                    Text(def.name)
                        .font(.system(size: 12, design: .monospaced))
                        .foregroundColor(inkOf(def.id))
                    hudText(runner.hud)
                        .font(.system(size: 10, design: .monospaced))
                        .padding(.top, 4).padding(.bottom, 8)
                    // Pályaméret (oszlop×sor)
                    HStack(spacing: 6) {
                        ForEach(MEMORY_SIZES, id: \.self) { v in
                            let chosen = (runner.opts["size"] ?? MEMORY_DEFAULT_SIZE) == v
                            Button(action: { runner.setSize(v) }) {
                                Text(memorySizeLabel(v))
                                    .font(.system(size: 12, weight: .medium, design: .monospaced))
                                    .foregroundColor(chosen ? Z.fg : Z.mutedFg)
                                    .lineLimit(1)
                                    .frame(maxWidth: .infinity, minHeight: 32)
                                    .background(chosen ? Z.secondary : Z.bg)
                                    .clipShape(RoundedRectangle(cornerRadius: 6))
                                    .overlay(RoundedRectangle(cornerRadius: 6).stroke(chosen ? Z.primary : Z.border, lineWidth: 2))
                            }
                        }
                    }
                    if let cd = def.options.first(where: { $0.key == "color" }) { colorRow(cd).padding(.top, 8) }
                    ZStack {
                        if let gm = runner.game as? Memory {
                            MemoryBoard(game: gm, time: now) { c, r in runner.memoryTap(c, r) }
                            if phase == .over || gm.over {
                                VStack(spacing: 6) {
                                    Text("KÉSZ!")
                                        .font(.system(size: 22, weight: .bold, design: .monospaced))
                                        .foregroundColor(Z.fg)
                                    Text("Koppints az új játékhoz")
                                        .font(.system(size: 12, design: .monospaced))
                                        .foregroundColor(Z.mutedFg)
                                }
                                .padding(.horizontal, 22).padding(.vertical, 14)
                                .background(Z.bg.opacity(0.9))
                                .clipShape(RoundedRectangle(cornerRadius: 16))
                                .overlay(RoundedRectangle(cornerRadius: 16).stroke(Z.primary, lineWidth: 2))
                                .allowsHitTesting(false)
                            }
                        }
                    }
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    .padding(.top, 10)
                }
                .padding(.horizontal, 10).padding(.vertical, 8)
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(Z.bg)
            .clipShape(RoundedRectangle(cornerRadius: 16))
            .overlay(RoundedRectangle(cornerRadius: 16).stroke(Z.border, lineWidth: 2))
    }

    private var flipperScreen: some View {
            TimelineView(.animation) { tl in
                let now = tl.date.timeIntervalSinceReferenceDate
                let _ = runner.advance(now)
                VStack(alignment: .leading, spacing: 0) {
                    Text(def.name)
                        .font(.system(size: 12, design: .monospaced))
                        .foregroundColor(inkOf(def.id))
                    hudText(runner.hud)
                        .font(.system(size: 10, design: .monospaced))
                        .padding(.top, 4).padding(.bottom, 6)
                    ZStack {
                        if let gm = runner.game as? Pinball {
                            PinballBoard(game: gm, time: now)
                            FlipperTouchLayer { side, down in runner.flipHold(side, down) }
                            if phase == .setup, let cd = def.options.first(where: { $0.key == "color" }) {
                                VStack {
                                    Spacer()
                                    colorRow(cd)
                                        .padding(.horizontal, 12).padding(.vertical, 8)
                                        .background(Z.bg.opacity(0.9))
                                        .clipShape(RoundedRectangle(cornerRadius: 12))
                                        .padding(.bottom, 16)
                                }
                            }
                            if phase == .setup || phase == .over {
                                VStack(spacing: 6) {
                                    if phase == .over {
                                        Text("JÁTÉK VÉGE")
                                            .font(.system(size: 22, weight: .bold, design: .monospaced))
                                            .foregroundColor(Z.fg)
                                        Text("PONT: \(Int(gm.score))")
                                            .font(.system(size: 16, design: .monospaced))
                                            .foregroundColor(hex("#fbd530"))
                                        Text("Koppints az új játékhoz")
                                            .font(.system(size: 12, design: .monospaced))
                                            .foregroundColor(Z.mutedFg)
                                    } else {
                                        Text("FLIPPER")
                                            .font(.system(size: 22, weight: .bold, design: .monospaced))
                                            .foregroundColor(Z.fg)
                                        Text("Bal / jobb oldal = flipper")
                                            .font(.system(size: 12, design: .monospaced))
                                            .foregroundColor(Z.mutedFg)
                                        Text("Indítás: tartsd lenyomva, engedd el")
                                            .font(.system(size: 12, design: .monospaced))
                                            .foregroundColor(Z.mutedFg)
                                        Text("Koppints a kezdéshez")
                                            .font(.system(size: 13, design: .monospaced))
                                            .foregroundColor(Z.primary)
                                    }
                                }
                                .padding(.horizontal, 22).padding(.vertical, 14)
                                .background(Z.bg.opacity(0.9))
                                .clipShape(RoundedRectangle(cornerRadius: 16))
                                .overlay(RoundedRectangle(cornerRadius: 16).stroke(Z.primary, lineWidth: 2))
                                .allowsHitTesting(false)
                            }
                        }
                    }
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                }
                .padding(.horizontal, 10).padding(.vertical, 8)
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(Z.bg)
            .clipShape(RoundedRectangle(cornerRadius: 16))
            .overlay(RoundedRectangle(cornerRadius: 16).stroke(Z.border, lineWidth: 2))
    }

    /// Színválasztó pöttyök (a játék indítása előtt).
    private func colorRow(_ d: OptDef) -> some View {
        HStack(spacing: 8) {
            Text("\(d.label):")
                .font(.system(size: 12, design: .monospaced))
                .foregroundColor(Z.mutedFg)
            ForEach(d.choices.indices, id: \.self) { ci in
                let c = d.choices[ci]
                let chosen = (opts[d.key] ?? d.choices.first?.value) == c.value
                Button(action: {
                    runner.setOpt(d.key, c.value)
                    opts[d.key] = c.value
                }) {
                    Circle()
                        .fill(c.color ?? Color.white)
                        .frame(width: 30, height: 30)
                        .overlay(Circle().stroke(chosen ? Z.fg : Z.border, lineWidth: chosen ? 3 : 1))
                }
            }
        }
    }

    private var optionsPanel: some View {
        VStack(alignment: .leading, spacing: 8) {
            ForEach(def.options.indices, id: \.self) { oi in
                let d = def.options[oi]
                HStack(alignment: .top, spacing: 8) {
                    Text("\(d.label):")
                        .font(.system(size: 12, design: .monospaced))
                        .foregroundColor(Z.mutedFg)
                        .frame(width: 64, alignment: .leading)
                        .padding(.top, 8)
                    LazyVGrid(columns: [GridItem(.adaptive(minimum: 40), spacing: 8)], alignment: .leading, spacing: 8) {
                        ForEach(d.choices.indices, id: \.self) { ci in
                            let c = d.choices[ci]
                            Button(action: {
                                runner.setOpt(d.key, c.value)
                                opts[d.key] = c.value
                            }) {
                                Text(c.label)
                                    .font(.system(size: 12, design: .monospaced))
                                    .foregroundColor(c.color ?? Z.fg)
                                    .lineLimit(1)
                                    .padding(.horizontal, 8).padding(.vertical, 4)
                                    .frame(minHeight: 32)
                                    .background(Z.bg)
                                    .clipShape(RoundedRectangle(cornerRadius: 6))
                                    .overlay(RoundedRectangle(cornerRadius: 6).stroke(opts[d.key] == c.value ? Z.primary : Z.border, lineWidth: 2))
                            }
                        }
                    }
                }
            }
        }
        .padding(.horizontal, 12).padding(.vertical, 8)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Z.bg.opacity(0.93))
    }

    /// A klasszikus (karakterrácsos) játékok képernyője: a rács a rendelkezésre álló terület minél nagyobb részét kitölti.
    private var standardScreen: some View {
        TimelineView(.animation) { tl in
            let _ = runner.advance(tl.date.timeIntervalSinceReferenceDate)
            VStack(alignment: .leading, spacing: 0) {
                if landscape {
                    HStack(spacing: 12) {
                        Text(def.name)
                            .font(.system(size: 12, design: .monospaced))
                            .foregroundColor(inkOf(def.id))
                        hudText(runner.hud)
                            .font(.system(size: 11, design: .monospaced))
                            .lineLimit(1)
                        Spacer(minLength: 0)
                    }
                    .padding(.horizontal, 6).padding(.bottom, 4)
                } else {
                    Text(def.name)
                        .font(.system(size: 12, design: .monospaced))
                        .foregroundColor(inkOf(def.id))
                        .padding(.horizontal, 6).padding(.top, 2)
                    hudText(runner.hud)
                        .font(.system(size: 11, design: .monospaced))
                        .padding(.horizontal, 6).padding(.top, 2).padding(.bottom, 6)
                }
                GeometryReader { area in
                    // Torzításmentes: a rács az eredeti oldalarányával tölti ki a területet.
                    let cap = 1.0
                    let h0 = min(area.size.height, area.size.width / runner.aspect * cap)
                    let w0 = min(area.size.width, h0 * runner.aspect * cap)
                    ZStack(alignment: .bottom) {
                        Canvas { ctx, size in
                            renderGrid(ctx, size, runner.grid)
                        }
                        .frame(width: w0, height: h0)
                        .contentShape(Rectangle())
                        .gesture(
                            DragGesture(minimumDistance: 0)
                                .onChanged { v in
                                    runner.canvasW = w0
                                    if !runner.gestureOpen {
                                        runner.gestureOpen = true
                                        runner.canvasDown(v.startLocation.x, v.startLocation.y, w0, h0)
                                    } else {
                                        runner.canvasMove(v.location.x, w0)
                                    }
                                }
                                .onEnded { _ in runner.gestureOpen = false; runner.canvasUp() }
                        )
                        if phase == .setup && !def.options.isEmpty {
                            optionsPanel
                        }
                    }
                    .frame(width: area.size.width, height: area.size.height, alignment: .center)
                }
            }
            .padding(.horizontal, 4).padding(.vertical, 6)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(Z.bg)
        .clipShape(RoundedRectangle(cornerRadius: 16))
        .overlay(RoundedRectangle(cornerRadius: 16).stroke(Z.border, lineWidth: 2))
    }
}

// MARK: - Memória tábla

private let memoryShapeColors: [Color] = ["#ef4444", "#f97316", "#eab308", "#22c55e", "#14b8a6", "#3b82f6", "#6366f1", "#a855f7", "#ec4899"].map { hex($0) }
private let memoryBack = hex("#6a4bd6")
private let memoryBackLine = hex("#9378f2")
private let memoryFace = hex("#f5f0e6")
private let memoryFaceDone = hex("#dcd3f7")

/// Az alakzatok Path-jai egységkoordinátákban (az első használatkor készülnek).
private let memoryShapePaths: [[(path: Path, cut: Bool)]] = MemoryShapes.shapes.map { ops in
    ops.map { op in
        var p = Path()
        let d = op.data
        if op.kind == 0 {
            p.addEllipse(in: CGRect(x: d[0] - d[2], y: d[1] - d[2], width: d[2] * 2, height: d[2] * 2))
        } else {
            p.move(to: CGPoint(x: d[0], y: d[1]))
            for i in stride(from: 2, to: d.count - 1, by: 2) { p.addLine(to: CGPoint(x: d[i], y: d[i + 1])) }
            p.closeSubpath()
        }
        return (path: p, cut: op.cut)
    }
}

private struct MemoryGeo { let cw: Double; let ch: Double; let gap: Double; let x0: Double; let y0: Double }

/// A lapok elrendezése: a rendelkezésre álló területet kitöltik, a lapok álló téglalapok (legfeljebb 1,45 arány).
private func memoryGeo(_ cols: Int, _ rows: Int, _ w: Double, _ h: Double, _ gap: Double) -> MemoryGeo {
    var cw = (w - gap * Double(cols + 1)) / Double(cols)
    var ch = (h - gap * Double(rows + 1)) / Double(rows)
    let maxRatio = 1.45
    if ch > cw * maxRatio { ch = cw * maxRatio }
    if cw > ch * maxRatio { cw = ch * maxRatio }
    cw = max(cw, 1); ch = max(ch, 1)
    let tw = cw * Double(cols) + gap * Double(cols - 1)
    let th = ch * Double(rows) + gap * Double(rows - 1)
    return MemoryGeo(cw: cw, ch: ch, gap: gap, x0: (w - tw) / 2, y0: (h - th) / 2)
}

struct MemoryBoard: View {
    let game: Memory
    /// Az aktuális idő: ettől számítja újra a nézet a képkockát (a játékállapot osztály, nem látszik változásnak).
    let time: Double
    let onCard: (Int, Int) -> Void

    var body: some View {
        GeometryReader { geo in
            Canvas { ctx, size in
                let _ = time
                let g = memoryGeo(game.cols, game.rows, size.width, size.height, 8)
                for i in 0..<(game.cols * game.rows) {
                    let c = i % game.cols, r = i / game.cols
                    let cx = g.x0 + Double(c) * (g.cw + g.gap) + g.cw / 2
                    let cy = g.y0 + Double(r) * (g.ch + g.gap) + g.ch / 2
                    let p = game.cardFlip(i)
                    let sx = max(0.04, abs(cos(p * Double.pi)))
                    let w = g.cw * sx
                    let radius = min(g.cw, g.ch) * 0.14
                    let left = cx - w / 2
                    let top = cy - g.ch / 2
                    let corner = CGSize(width: radius * sx, height: radius)
                    if p < 0.5 {
                        ctx.fill(Path(roundedRect: CGRect(x: left, y: top, width: w, height: g.ch), cornerSize: corner), with: .color(game.backColor))
                        let inset = min(g.cw, g.ch) * 0.1
                        let iw = w - inset * 2 * sx
                        if iw > 2 {
                            ctx.stroke(
                                Path(roundedRect: CGRect(x: cx - iw / 2, y: top + inset, width: iw, height: g.ch - inset * 2),
                                     cornerSize: CGSize(width: radius * 0.6 * sx, height: radius * 0.6)),
                                with: .color(tlight(game.backColor, 0.3)), lineWidth: 2)
                        }
                        let dot = min(g.cw, g.ch) * 0.12
                        ctx.fill(Path(ellipseIn: CGRect(x: cx - dot * sx, y: cy - dot, width: dot * 2 * sx, height: dot * 2)), with: .color(tlight(game.backColor, 0.3)))
                    } else {
                        let done = game.cardDone(i)
                        let face = done ? memoryFaceDone : memoryFace
                        let rect = CGRect(x: left, y: top, width: w, height: g.ch)
                        ctx.fill(Path(roundedRect: rect, cornerSize: corner), with: .color(face))
                        if done { ctx.stroke(Path(roundedRect: rect, cornerSize: corner), with: .color(Z.primary), lineWidth: 3) }
                        let ink = memoryShapeColors[game.cardColor(i) % memoryShapeColors.count]
                        let s = min(g.cw, g.ch) * 0.34
                        var c2 = ctx
                        c2.translateBy(x: cx, y: cy)
                        c2.scaleBy(x: s * sx, y: s)
                        for item in memoryShapePaths[game.cardShape(i)] {
                            c2.fill(item.path, with: .color(item.cut ? face : ink))
                        }
                    }
                    if game.started && !game.over && i == game.cursor {
                        let o = 4.0
                        ctx.stroke(
                            Path(roundedRect: CGRect(x: cx - g.cw / 2 - o, y: top - o, width: g.cw + 2 * o, height: g.ch + 2 * o),
                                 cornerSize: CGSize(width: radius + o, height: radius + o)),
                            with: .color(.white), lineWidth: 3)
                    }
                }
            }
            .contentShape(Rectangle())
            .gesture(
                SpatialTapGesture().onEnded { v in
                    let g = memoryGeo(game.cols, game.rows, geo.size.width, geo.size.height, 8)
                    let c = Int(((v.location.x - g.x0) / (g.cw + g.gap)).rounded(.down))
                    let r = Int(((v.location.y - g.y0) / (g.ch + g.gap)).rounded(.down))
                    onCard(c, r)
                }
            )
        }
    }
}

// MARK: - Flipper

/// Többujjas érintés: a tábla bal fele a bal, a jobb fele a jobb flippert tartja lenyomva.
final class FlipperTouchUIView: UIView {
    var onHold: ((Int, Bool) -> Void)?
    private var sides: [UITouch: Int] = [:]

    override func touchesBegan(_ touches: Set<UITouch>, with event: UIEvent?) {
        for t in touches {
            let s = t.location(in: self).x < bounds.width / 2 ? -1 : 1
            sides[t] = s
            onHold?(s, true)
        }
    }

    override func touchesEnded(_ touches: Set<UITouch>, with event: UIEvent?) {
        for t in touches {
            if let s = sides.removeValue(forKey: t) { onHold?(s, false) }
        }
    }

    override func touchesCancelled(_ touches: Set<UITouch>, with event: UIEvent?) {
        touchesEnded(touches, with: event)
    }
}

struct FlipperTouchLayer: UIViewRepresentable {
    let onHold: (Int, Bool) -> Void

    func makeUIView(context: Context) -> FlipperTouchUIView {
        let v = FlipperTouchUIView()
        v.isMultipleTouchEnabled = true
        v.backgroundColor = .clear
        v.onHold = onHold
        return v
    }

    func updateUIView(_ v: FlipperTouchUIView, context: Context) { v.onHold = onHold }
}

private let pinTableBg = hex("#130b30")
private let pinRim = hex("#ff5fd2")
private let pinBumper: [Color] = [hex("#2bffff"), hex("#fbd530"), hex("#5dfd6d")]

private func mixColor(_ a: (Double, Double, Double), _ b: (Double, Double, Double), _ t: Double) -> Color {
    let k = max(0, min(1, t))
    return Color(.sRGB, red: a.0 + (b.0 - a.0) * k, green: a.1 + (b.1 - a.1) * k, blue: a.2 + (b.2 - a.2) * k, opacity: 1)
}

private let pinBumperRGB: [(Double, Double, Double)] = [(0.169, 1.0, 1.0), (0.984, 0.835, 0.188), (0.365, 0.992, 0.427)]

private let pinTablePath: Path = {
    var p = Path()
    p.move(to: CGPoint(x: 12, y: 180))
    let n = 28
    for i in 1...n {
        let a = Double.pi + Double.pi * Double(i) / Double(n)
        p.addLine(to: CGPoint(x: 180 + 168 * cos(a), y: 180 + 168 * sin(a)))
    }
    p.addLine(to: CGPoint(x: 348, y: 690)); p.addLine(to: CGPoint(x: 316, y: 690)); p.addLine(to: CGPoint(x: 316, y: 500))
    p.addLine(to: CGPoint(x: 246, y: 592)); p.addLine(to: CGPoint(x: 246, y: 700)); p.addLine(to: CGPoint(x: 82, y: 700))
    p.addLine(to: CGPoint(x: 82, y: 592)); p.addLine(to: CGPoint(x: 12, y: 500))
    p.closeSubpath()
    return p
}()

struct PinballBoard: View {
    let game: Pinball
    /// Az aktuális idő: ettől számítja újra a nézet a képkockát.
    let time: Double

    var body: some View {
        Canvas { ctx, size in
            let _ = time
            let fit = min(size.width / PIN_W, size.height / PIN_H)
            // Fekvő (széles) területen közelebbi nézet: a kamera függőlegesen követi a labdát.
            let wide = size.width > size.height
            let sc = wide ? min(size.width / PIN_W, fit * 2) : fit
            let ox = (size.width - PIN_W * sc) / 2
            let oy: Double = wide
                ? max(size.height - PIN_H * sc, min(0, size.height / 2 - game.by * sc))
                : (size.height - PIN_H * sc) / 2
            var c = ctx
            c.translateBy(x: ox, y: oy)
            c.scaleBy(x: sc, y: sc)
            drawPinball(&c, game)
        }
    }
}

private func drawPinball(_ c: inout GraphicsContext, _ g: Pinball) {
    // pálya
    c.fill(pinTablePath, with: .color(pinTableBg))
    c.fill(pinTablePath, with: .radialGradient(
        Gradient(colors: [Z.primary.opacity(0.2), Z.primary.opacity(0)]),
        center: CGPoint(x: 180, y: 330), startRadius: 0, endRadius: 260))
    c.draw(Text("ZENITH").font(.system(size: 40, weight: .bold, design: .monospaced)).foregroundColor(Color.white.opacity(0.08)), at: CGPoint(x: 164, y: 410))
    c.draw(Text("F L I P P E R").font(.system(size: 18, weight: .bold, design: .monospaced)).foregroundColor(Color.white.opacity(0.08)), at: CGPoint(x: 164, y: 446))

    // falak, sling-ek, kapu
    for s in g.segs {
        var p = Path()
        p.move(to: CGPoint(x: s.x1, y: s.y1)); p.addLine(to: CGPoint(x: s.x2, y: s.y2))
        switch s.k {
        case 1:
            let fl = g.sflash[s.x1 < 150 ? 0 : 1]
            c.stroke(p, with: .color(mixColor((0.984, 0.835, 0.188), (1, 1, 1), fl)), style: StrokeStyle(lineWidth: 7 + 3 * fl, lineCap: .round))
        case 2:
            c.stroke(p, with: .color(hex("#5ac8ff")), style: StrokeStyle(lineWidth: 3, lineCap: .round))
        default:
            c.stroke(p, with: .color(pinRim), style: StrokeStyle(lineWidth: 4, lineCap: .round))
        }
    }

    // oszlopok és bumperek
    for i in g.circs.indices {
        let q = g.circs[i]
        if q.k == 1 {
            let col = pinBumper[i % pinBumper.count]
            let fl = g.flash[i]
            let lit = g.lamps[i]
            let r = q.r * (1 + 0.12 * fl)
            c.fill(Path(ellipseIn: CGRect(x: q.x - r - 10, y: q.y - r - 10, width: (r + 10) * 2, height: (r + 10) * 2)), with: .color(col.opacity(0.10 + 0.25 * fl)))
            c.fill(Path(ellipseIn: CGRect(x: q.x - r, y: q.y - r, width: r * 2, height: r * 2)), with: .color(hex("#0b0720")))
            c.fill(Path(ellipseIn: CGRect(x: q.x - r + 4, y: q.y - r + 4, width: (r - 4) * 2, height: (r - 4) * 2)), with: .color(col.opacity(min(1, (lit ? 0.45 : 0.16) + 0.5 * fl))))
            c.stroke(Path(ellipseIn: CGRect(x: q.x - r, y: q.y - r, width: r * 2, height: r * 2)),
                     with: .color(mixColor(pinBumperRGB[i % pinBumperRGB.count], (1, 1, 1), fl)), lineWidth: 4)
            c.fill(Path(ellipseIn: CGRect(x: q.x - 5, y: q.y - 5, width: 10, height: 10)),
                   with: .color(mixColor(pinBumperRGB[i % pinBumperRGB.count], (1, 1, 1), 0.6)))
        } else {
            let rect = CGRect(x: q.x - q.r, y: q.y - q.r, width: q.r * 2, height: q.r * 2)
            c.fill(Path(ellipseIn: rect), with: .color(hex("#8c86a6")))
            c.stroke(Path(ellipseIn: rect), with: .color(hex("#e6e0ff")), lineWidth: 2)
        }
    }

    // indító: rúgó és dugattyú
    let headY = 662 + g.charge * 22
    var spring = Path()
    spring.move(to: CGPoint(x: 332, y: headY))
    var k = 0
    var yy = headY + 4
    while yy < 690 {
        spring.addLine(to: CGPoint(x: k % 2 == 0 ? 324 : 340, y: yy))
        yy += 5; k += 1
    }
    spring.addLine(to: CGPoint(x: 332, y: 690))
    c.stroke(spring, with: .color(hex("#b8b2d0")), lineWidth: 2)
    c.fill(Path(CGRect(x: 322, y: headY - 4, width: 20, height: 6)), with: .color(hex("#e6e0ff")))

    // flipperek
    for f in 0...1 {
        let px = f == 0 ? 82.0 : 246.0
        let py = 592.0
        let sg = f == 0 ? 1.0 : -1.0
        let a = g.th[f]
        let dx = sg * cos(a)
        let dy = sin(a)
        let tx = px + dx * 70
        let ty = py + dy * 70
        let nx = -dy
        let ny = dx
        var body = Path()
        body.move(to: CGPoint(x: px + nx * 9, y: py + ny * 9))
        body.addLine(to: CGPoint(x: tx + nx * 5, y: ty + ny * 5))
        body.addLine(to: CGPoint(x: tx - nx * 5, y: ty - ny * 5))
        body.addLine(to: CGPoint(x: px - nx * 9, y: py - ny * 9))
        body.closeSubpath()
        let col = g.held[f] ? Color.white : hex("#d9ccff")
        c.fill(body, with: .color(col))
        c.fill(Path(ellipseIn: CGRect(x: px - 9, y: py - 9, width: 18, height: 18)), with: .color(col))
        c.fill(Path(ellipseIn: CGRect(x: tx - 5, y: ty - 5, width: 10, height: 10)), with: .color(col))
        c.fill(Path(ellipseIn: CGRect(x: px - 3.5, y: py - 3.5, width: 7, height: 7)), with: .color(hex("#7a5be0")))
    }

    // labda
    if g.state != 2 {
        c.fill(Path(ellipseIn: CGRect(x: g.bx - 10 + 3, y: g.by - 10 + 4, width: 20, height: 20)), with: .color(Color.black.opacity(0.33)))
        c.fill(Path(ellipseIn: CGRect(x: g.bx - 10, y: g.by - 10, width: 20, height: 20)), with: .radialGradient(
            Gradient(colors: [tlight(g.ballColor, 0.75), g.ballColor, tdark(g.ballColor, 0.6)]),
            center: CGPoint(x: g.bx - 3.5, y: g.by - 3.5), startRadius: 0, endRadius: 13))
    }

    // indítás: erősségcsík
    if g.state == 0 && g.started && !g.over {
        let bw = 110.0
        let bx0 = 164.0 - bw / 2
        c.fill(Path(CGRect(x: bx0, y: 672, width: bw, height: 9)), with: .color(Z.secondary))
        c.fill(Path(CGRect(x: bx0, y: 672, width: bw * g.charge, height: 9)),
               with: .color(mixColor((0.365, 0.992, 0.427), (1, 0.37, 0.37), g.charge)))
        c.stroke(Path(CGRect(x: bx0, y: 672, width: bw, height: 9)), with: .color(Z.primary), lineWidth: 1.5)
        if g.charge <= 0 {
            c.draw(Text("TARTSD LENYOMVA AZ INDÍTÁSHOZ").font(.system(size: 12, weight: .bold, design: .monospaced)).foregroundColor(Z.fg.opacity(0.8)), at: CGPoint(x: 164, y: 662))
        }
    }

    // üzenet
    if g.msgT > 0 && !g.msg.isEmpty {
        let al = min(1, g.msgT * 2)
        c.draw(Text(g.msg).font(.system(size: 26, weight: .bold, design: .monospaced)).foregroundColor(hex("#ffd7ff").opacity(al)), at: CGPoint(x: 164, y: 380))
    }
}

// MARK: - Fő nézet

struct ZenithRootView: View {
    @State private var selected: Int? = nil
    @State private var cursor = 0
    @State private var best: [Int] = []

    private func loadBest() {
        best = GAMES.map { g in
            var key = g.id
            if g.id == "memory" {
                let size = UserDefaults.standard.string(forKey: "zenith_memory_size") ?? ""
                if MEMORY_SIZES.contains(size) && size != MEMORY_DEFAULT_SIZE { key = "memory_\(size)" }
            }
            return UserDefaults.standard.integer(forKey: "zenith_\(key)_hs")
        }
    }

    var body: some View {
        ZStack {
            Z.bg.ignoresSafeArea()
            GeometryReader { geo in
                let landscape = geo.size.width > geo.size.height
                let small = !landscape && geo.size.width <= 380
                // Játék közben és fekvő módban szinte teljes képernyős a konzol: kisebb margó, nincs cím és jelmondat.
                let full = landscape || (selected.map { GAMES.indices.contains($0) } ?? false)
                let gap = small ? 10.0 : 12.0
                let padX = full ? 6.0 : (small ? 8.0 : 16.0)
                let padY = full ? 6.0 : (small ? 12.0 : 24.0)
                let availW = geo.size.width - padX * 2
                let availH = geo.size.height - padY * 2
                let fixed = 40.0 + 16.0 + gap * 2 + 40.0 + 116.0
                let byHeight = 40.0 + (availH - fixed) * 0.75
                let hw = full ? availW : max(220.0, min(480.0, min(availW, byHeight)))
                let pad = full ? 8.0 : (small ? 10.0 : 14.0)
                let corner = full ? 28.0 : 44.0
                let handheldH: CGFloat? = full ? CGFloat(max(200.0, availH)) : nil
                let screenW = hw - 2 * pad - 8 - 4
                VStack(spacing: gap) {
                    if !full {
                        HStack(spacing: 10) {
                            Image("zenith_icon").interpolation(.none).resizable().frame(width: 36, height: 36)
                            Text("ZENITH GAMES")
                                .font(.system(size: small ? 20 : 24, weight: .bold, design: .monospaced))
                                .foregroundColor(Z.primary)
                        }
                    }
                    VStack(spacing: 0) {
                        if let sel = selected, GAMES.indices.contains(sel) {
                            PlayerView(def: GAMES[sel], screenW: screenW, landscape: landscape, onExit: { selected = nil; loadBest() })
                                .id(GAMES[sel].id)
                        } else if landscape {
                            ZStack {
                                GameMenu(cursor: $cursor, best: best, compact: true, onPick: { selected = $0 })
                                    .background(Z.bg)
                                    .clipShape(RoundedRectangle(cornerRadius: 16))
                                    .overlay(RoundedRectangle(cornerRadius: 16).stroke(Z.border, lineWidth: 2))
                                    .padding(.horizontal, SIDE_W)
                                ConsoleControlsSide(
                                    repeatOn: true,
                                    onStick: { _, dy in if dy != 0 { cursor = (cursor + dy + GAMES.count) % GAMES.count } },
                                    onPress: { selected = cursor }
                                )
                            }
                        } else {
                            GameMenu(cursor: $cursor, best: best, onPick: { selected = $0 })
                                .background(Z.bg)
                                .clipShape(RoundedRectangle(cornerRadius: 16))
                                .overlay(RoundedRectangle(cornerRadius: 16).stroke(Z.border, lineWidth: 2))
                            ConsoleControls(
                                repeatOn: true,
                                onStick: { _, dy in if dy != 0 { cursor = (cursor + dy + GAMES.count) % GAMES.count } },
                                onPress: { selected = cursor }
                            )
                        }
                    }
                    .padding(pad)
                    .frame(width: hw, height: handheldH)
                    .background(RoundedRectangle(cornerRadius: corner).fill(Z.card))
                    .overlay(RoundedRectangle(cornerRadius: corner).stroke(Z.primary, lineWidth: full ? 3 : 4))
                    .shadow(color: Z.primary.opacity(0.35), radius: full ? 12 : 22)
                    if !full {
                        Text("Life is a game...")
                            .font(.system(size: 12, design: .monospaced))
                            .foregroundColor(Z.mutedFg)
                    }
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
            }
        }
        .preferredColorScheme(.dark)
        .onAppear { loadBest() }
    }
}
