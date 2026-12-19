package hu.zenith.gamebox.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import hu.zenith.gamebox.R
import hu.zenith.gamebox.app.Prefs
import hu.zenith.gamebox.app.UpdateViewModel
import hu.zenith.gamebox.game.CH
import hu.zenith.gamebox.game.CW
import hu.zenith.gamebox.game.GAMES
import hu.zenith.gamebox.game.GameDef
import hu.zenith.gamebox.game.GameOpts
import hu.zenith.gamebox.game.MEMORY_DEFAULT_SIZE
import hu.zenith.gamebox.game.Memory
import hu.zenith.gamebox.game.OptDef
import hu.zenith.gamebox.game.Pinball
import hu.zenith.gamebox.game.memorySizeLabel
import hu.zenith.gamebox.game.Grid
import hu.zenith.gamebox.game.Seg
import hu.zenith.gamebox.game.TermGame
import kotlinx.coroutines.isActive
import java.io.File
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min

@Composable
fun ZenithApp(prefs: Prefs, vibrate: (Long) -> Unit, updateVm: UpdateViewModel, onInstall: (File) -> Unit) {
    var selected by remember { mutableStateOf<Int?>(null) }
    var cursor by remember { mutableIntStateOf(0) }
    BackHandler(enabled = selected != null) { selected = null }
    Box(Modifier.fillMaxSize().background(Z.Background)) {
        ConsolePage(
            selected = selected,
            cursor = cursor,
            onCursor = { cursor = it },
            onSelect = { selected = it },
            prefs = prefs,
            vibrate = vibrate,
        )
        UpdateOverlay(updateVm, onInstall)
    }
}

// ---------------------------------------------------------------------------------------------
// Konzol-oldal: cím, kézi konzol (képernyő + gombok), jelmondat
// ---------------------------------------------------------------------------------------------

@Composable
private fun ConsolePage(
    selected: Int?,
    cursor: Int,
    onCursor: (Int) -> Unit,
    onSelect: (Int?) -> Unit,
    prefs: Prefs,
    vibrate: (Long) -> Unit,
) {
    val ins = WindowInsets.safeDrawing.asPaddingValues()
    val ld = LocalLayoutDirection.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val landscape = maxWidth > maxHeight
        val small = !landscape && maxWidth <= 380.dp
        val playing = if (selected == null) null else GAMES.getOrNull(selected)
        // Játék közben és fekvő módban szinte teljes képernyős a konzol: kisebb margó, nincs cím és jelmondat.
        val full = playing != null || landscape
        val padT = maxOf(if (full) 6.dp else if (small) 12.dp else 24.dp, ins.calculateTopPadding())
        val padB = maxOf(if (full) 6.dp else if (small) 16.dp else 24.dp, ins.calculateBottomPadding())
        val padL = maxOf(if (full) 6.dp else if (small) 8.dp else 16.dp, ins.calculateLeftPadding(ld))
        val padR = maxOf(if (full) 6.dp else if (small) 8.dp else 16.dp, ins.calculateRightPadding(ld))
        val availW = maxWidth - padL - padR
        val availH = maxHeight - padT - padB
        val gap = if (small) 10.dp else 12.dp
        // Cím (40) + jelmondat (16) + két hézag + a konzol kerete/belső margója (40) + gombsor (116) levonása után
        // a képernyő 3:4 arányú; ha nem fér el magasságban, a konzol keskenyebb lesz.
        val fixed = 40.dp + 16.dp + gap + gap + 40.dp + 116.dp
        val byHeight = 40.dp + (availH - fixed) * 0.75f
        val hw = if (full) availW else minOf(480.dp, availW, byHeight).coerceAtLeast(220.dp)

        Column(
            modifier = Modifier.fillMaxSize().padding(start = padL, end = padR, top = padT, bottom = padB),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(gap, Alignment.CenterVertically),
        ) {
            if (!full) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Image(
                    bitmap = ImageBitmap.imageResource(R.drawable.zenith_icon),
                    contentDescription = null,
                    modifier = Modifier.size(36.dp),
                    filterQuality = FilterQuality.None,
                )
                Text(
                    "ZENITH GAMES", color = Z.Primary, fontSize = if (small) 20.sp else 24.sp,
                    fontWeight = FontWeight.Bold, fontFamily = Z.Term, textAlign = TextAlign.Center,
                )
            }
            Handheld(hw = hw, small = small, full = full) {
                val def = playing
                if (def != null) {
                    PlayerScreen(def = def, prefs = prefs, vibrate = vibrate, landscape = landscape, onExit = { onSelect(null) })
                } else {
                    val best = remember { GAMES.map { prefs.best(bestIdFor(it, loadOpts(it, prefs))) } }
                    val stick: (Int, Int) -> Unit = { _, dy -> if (dy != 0) onCursor((cursor + dy + GAMES.size) % GAMES.size) }
                    if (landscape) {
                        Box(Modifier.fillMaxSize()) {
                            Box(Modifier.fillMaxSize().padding(horizontal = SIDE_W)) {
                                Screen(Modifier.fillMaxSize()) {
                                    GameMenu(cursor = cursor, best = best, compact = true, onHover = onCursor, onPick = { onSelect(it) })
                                }
                            }
                            ConsoleControlsSide(repeat = true, onStick = stick, onPress = { onSelect(cursor) })
                        }
                    } else {
                        Screen {
                            GameMenu(cursor = cursor, best = best, compact = false, onHover = onCursor, onPick = { onSelect(it) })
                        }
                        ConsoleControls(repeat = true, onStick = stick, onPress = { onSelect(cursor) })
                    }
                }
            }
            if (!full) Text("Life is a game...", color = Z.MutedFg, fontSize = 12.sp, fontFamily = Z.Term)
        }
    }
}

/** Fekvő módban a képernyő két oldalán a gombok számára fenntartott szélesség. */
private val SIDE_W = 104.dp

/** Puha, színes külső fény egy lekerekített téglalap körül (a CSS box-shadow glow megfelelője). */
private fun Modifier.softGlow(color: Color, extent: Dp, corner: Dp, peak: Float): Modifier = drawBehind {
    val e = extent.toPx()
    val n = 10
    for (i in 0 until n) {
        val t = (i + 1) / n.toFloat()
        val off = e * t
        drawRoundRect(
            color = color.copy(alpha = peak * (1f - t) * (1f - t)),
            topLeft = Offset(-off, -off),
            size = Size(size.width + 2f * off, size.height + 2f * off),
            cornerRadius = CornerRadius(corner.toPx() + off),
            style = Stroke(width = e / n + 1f),
        )
    }
}

@Composable
private fun Handheld(hw: Dp, small: Boolean, full: Boolean, content: @Composable ColumnScope.() -> Unit) {
    val corner = if (full) 28.dp else 44.dp
    val shape = RoundedCornerShape(corner)
    Column(
        modifier = Modifier
            .width(hw)
            .then(if (full) Modifier.fillMaxHeight() else Modifier)
            .softGlow(Z.Primary, if (full) 14.dp else 28.dp, corner, 0.32f)
            .clip(shape)
            .background(Z.Card)
            .border(if (full) 3.dp else 4.dp, Z.Primary, shape)
            .padding(if (full) 8.dp else if (small) 10.dp else 14.dp),
    ) { content() }
}

@Composable
private fun Screen(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier.fillMaxWidth().clip(shape).background(Z.Background).border(2.dp, Z.Border, shape).padding(2.dp),
    ) { content() }
}

// ---------------------------------------------------------------------------------------------
// Játékmenü
// ---------------------------------------------------------------------------------------------

@Composable
private fun GameMenu(cursor: Int, best: List<Int>, compact: Boolean, onHover: (Int) -> Unit, onPick: (Int) -> Unit) {
    val scroll = rememberScrollState()
    val originX = remember { floatArrayOf(0f, 0f) }
    val bounds = remember { arrayOfNulls<androidx.compose.ui.geometry.Rect>(GAMES.size) }
    val tops = remember { FloatArray(GAMES.size) }
    val heights = remember { FloatArray(GAMES.size) }
    val hoverCb by rememberUpdatedState(onHover)
    val pickCb by rememberUpdatedState(onPick)
    val density = LocalDensity.current
    val itemShape = RoundedCornerShape(8.dp)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (compact) Modifier.fillMaxHeight() else Modifier.aspectRatio(3f / 4f))
            .onGloballyPositioned { c -> val p = c.positionInRoot(); originX[0] = p.x; originX[1] = p.y }
            .pointerInput(Unit) {
                fun idxAt(local: Offset): Int? {
                    val rx = originX[0] + local.x
                    val ry = originX[1] + local.y
                    for (i in bounds.indices) {
                        val b = bounds[i] ?: continue
                        if (rx >= b.left && rx <= b.right && ry >= b.top && ry <= b.bottom) return i
                    }
                    return null
                }
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val startY = down.position.y
                    var moved = false
                    idxAt(down.position)?.let { hoverCb(it) }
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (ch.changedToUpIgnoreConsumed()) {
                            if (!moved) idxAt(ch.position)?.let { pickCb(it) }
                            break
                        }
                        if (abs(ch.position.y - startY) > 12.dp.toPx()) moved = true
                        idxAt(ch.position)?.let { hoverCb(it) }
                        ch.consume()
                    }
                }
            },
    ) {
        val viewportPx = with(density) { maxHeight.toPx() }
        val padPx = with(density) { (if (compact) 8.dp else 18.dp).toPx() }
        LaunchedEffect(cursor) {
            val top = tops[cursor] + padPx
            val bottom = top + heights[cursor]
            if (top < scroll.value) scroll.animateScrollTo((top - padPx).toInt().coerceAtLeast(0))
            else if (bottom > scroll.value + viewportPx) scroll.animateScrollTo((bottom + padPx - viewportPx).toInt())
        }
        Image(
            bitmap = ImageBitmap.imageResource(R.drawable.zenith_start),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alpha = 0.75f,
            filterQuality = FilterQuality.None,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scroll, enabled = false)
                .heightIn(min = maxHeight)
                .padding(horizontal = if (compact) 60.dp else 30.dp, vertical = if (compact) 8.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp, Alignment.CenterVertically),
        ) {
            GAMES.forEachIndexed { i, g ->
                val sel = i == cursor
                val scale by animateFloatAsState(
                    targetValue = if (sel) 1.1f else 1f,
                    animationSpec = tween<Float>(180),
                    label = "menuScale",
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (sel) 1f else 0f)
                        .graphicsLayer { scaleX = scale; scaleY = scale }
                        .onGloballyPositioned { c ->
                            bounds[i] = c.boundsInRoot()
                            tops[i] = c.positionInParent().y
                            heights[i] = c.size.height.toFloat()
                        }
                        .then(if (sel) Modifier.softGlow(Z.Dino, 14.dp, 8.dp, 0.55f) else Modifier)
                        .clip(itemShape)
                        .background(Z.Background.copy(alpha = 0.88f))
                        .border(2.dp, if (sel) Z.Dino else Z.Border, itemShape)
                        .heightIn(min = if (compact) (if (sel) 34.dp else 28.dp) else (if (sel) 44.dp else 34.dp))
                        .padding(horizontal = 12.dp, vertical = if (compact) 4.dp else 8.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "${i + 1}) ${g.name.replace("ZENITH ", "")}",
                            color = inkOf(g.id), fontSize = if (compact) (if (sel) 14.sp else 12.sp) else (if (sel) 15.sp else 13.sp),
                            fontFamily = Z.Term, fontWeight = FontWeight.Medium,
                        )
                        Text("BEST ${best.getOrElse(i) { 0 }}", color = Z.MutedFg, fontSize = 10.sp, fontFamily = Z.Term)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Játékfelület
// ---------------------------------------------------------------------------------------------

private enum class Phase { SETUP, PLAY, OVER }

private class PlayerState(opts: Map<String, String>) {
    var phase by mutableStateOf(Phase.SETUP)
    var run by mutableIntStateOf(0)
    var hud by mutableStateOf<List<Seg>>(emptyList())
    var opts by mutableStateOf(opts)
    var aspect by mutableFloatStateOf(60f * CW / (21f * CH))
    var game by mutableStateOf<TermGame?>(null)
    var canvasW = 0f
}

private fun loadOpts(def: GameDef, prefs: Prefs): Map<String, String> =
    def.options.associate { d ->
        val stored = prefs.opt(def.id, d.key)
        d.key to (if (!stored.isNullOrEmpty()) stored else (d.choices.firstOrNull()?.value ?: ""))
    }

/** A rekord kulcsa: a memóriánál pályaméretenként külön (a 4×4 a régi kulcsot használja tovább). */
private fun bestIdFor(def: GameDef, opts: Map<String, String>): String {
    if (def.id != "memory") return def.id
    val size = opts["size"]?.takeIf { it.isNotEmpty() } ?: MEMORY_DEFAULT_SIZE
    return if (size == MEMORY_DEFAULT_SIZE) def.id else "memory_$size"
}

@Composable
private fun PlayerScreen(def: GameDef, prefs: Prefs, vibrate: (Long) -> Unit, landscape: Boolean, onExit: () -> Unit) {
    val st = remember(def) { PlayerState(loadOpts(def, prefs)) }
    val holder = remember(def) { GridHolder() }

    // A játék (újra)létrehozása indításkor, újraindításkor és a beállítás-képernyőn tett választáskor.
    LaunchedEffect(def, st.opts, st.run) {
        val bestId = bestIdFor(def, st.opts)
        val best = prefs.best(bestId)
        val gm = def.make(GameOpts(best, st.opts, vibrate))
        if (st.phase == Phase.PLAY) gm.start()
        st.game = gm
        st.aspect = ((gm.W + 2) * CW).toFloat() / ((gm.H + 2) * CH).toFloat()
        val grid = Grid(gm.W + 2, gm.H + 2)
        holder.grid = grid
        var acc = 0.0
        var last = withFrameMillis { it }.toDouble()
        var overAt = 0.0
        while (isActive) {
            val t = withFrameMillis { it }.toDouble()
            acc += min(200.0, t - last)
            last = t
            var d = gm.delay()
            while (acc >= d) { acc -= d; gm.tick(); d = gm.delay() }
            if (gm.over && st.phase == Phase.PLAY) {
                if (overAt == 0.0) {
                    overAt = t
                    val sc = gm.score.toInt()
                    if (sc > best) prefs.setBest(bestId, sc)
                } else if (t - overAt > 800) st.phase = Phase.OVER
            }
            gm.draw(grid)
            st.hud = gm.hud()
            holder.frame.longValue = holder.frame.longValue + 1L
        }
    }

    fun controlTap(side: Int) {
        val gm = st.game ?: return
        if (st.phase == Phase.OVER || (gm.over && def.id != "flipper")) {
            st.phase = Phase.PLAY
            st.run += 1
            return
        }
        if (st.phase == Phase.SETUP) {
            st.phase = Phase.PLAY
            gm.start()
            if (def.id == "flipper") return
        }
        gm.tap(floor(gm.W * (if (side < 0) 0.25 else 0.75)).toInt(), side)
        gm.hold(side, true)
    }

    fun controlRelease(side: Int) {
        st.game?.hold(side, false)
    }

    fun flipHold(side: Int, down: Boolean) {
        val gm = st.game ?: return
        if (!down) { gm.hold(side, false); return }
        if (st.phase == Phase.OVER) { st.phase = Phase.PLAY; st.run += 1; return }
        if (st.phase == Phase.SETUP) { st.phase = Phase.PLAY; gm.start(); return }
        gm.hold(side, true)
    }

    fun controlDrag(dx: Float) {
        val gm = st.game ?: return
        if (st.canvasW <= 0f || st.phase != Phase.PLAY || gm.over) return
        gm.drag((dx * (gm.W + 2) / st.canvasW).toDouble())
    }

    fun memoryTap(c: Int, r: Int) {
        val gm = st.game as? Memory ?: return
        if (st.phase == Phase.OVER || gm.over) { st.phase = Phase.PLAY; st.run += 1; return }
        if (c !in 0 until gm.cols || r !in 0 until gm.rows) return
        if (st.phase == Phase.SETUP) { st.phase = Phase.PLAY; gm.start() }
        gm.tapAt(c, r)
    }

    fun pickColor(v: String) {
        if (st.opts["color"] == v) return
        prefs.setOpt(def.id, "color", v)
        st.opts = st.opts + ("color" to v)
    }

    fun memorySize(v: String) {
        if (st.opts["size"] == v) return
        prefs.setOpt(def.id, "size", v)
        st.phase = Phase.SETUP
        st.opts = st.opts + ("size" to v)
    }

    val screen: @Composable (Modifier) -> Unit = { m ->
        if (def.id == "memory") MemoryScreen(
            def = def, st = st, holder = holder,
            onCard = { c, r -> memoryTap(c, r) },
            onSize = { memorySize(it) },
            onColor = { pickColor(it) },
            landscape = landscape,
            modifier = m,
        ) else if (def.id == "flipper") PinballScreen(
            def = def, st = st, holder = holder,
            onHold = { side, down -> flipHold(side, down) },
            onColor = { pickColor(it) },
            landscape = landscape,
            modifier = m,
        ) else GameScreen(def = def, st = st, holder = holder, prefs = prefs, landscape = landscape, modifier = m)
    }
    val over = st.phase == Phase.OVER
    val onStickCb: (Int, Int) -> Unit = { dx, dy ->
        val gm = st.game
        if (gm != null && st.phase == Phase.PLAY && !gm.over) gm.dir(dx, dy)
    }
    val onPressCb: () -> Unit = {
        val gm = st.game
        if (gm != null && st.phase == Phase.PLAY && !gm.over) gm.press()
    }
    if (landscape) {
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().padding(horizontal = SIDE_W)) { screen(Modifier.fillMaxSize()) }
            ConsoleControlsSide(
                onMenu = onExit, over = over,
                onTap = { side -> controlTap(side) },
                onRelease = { side -> controlRelease(side) },
                onDrag = { dx -> controlDrag(dx) },
                onStick = onStickCb, onPress = onPressCb,
            )
        }
    } else {
        Column(Modifier.fillMaxSize()) {
            screen(Modifier.weight(1f))
            ConsoleControls(
                onMenu = onExit, over = over,
                onTap = { side -> controlTap(side) },
                onRelease = { side -> controlRelease(side) },
                onDrag = { dx -> controlDrag(dx) },
                onStick = onStickCb, onPress = onPressCb,
            )
        }
    }
}

/** A klasszikus (karakterrácsos) játékok képernyője: a rács a rendelkezésre álló terület minél nagyobb részét kitölti. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GameScreen(
    def: GameDef,
    st: PlayerState,
    holder: GridHolder,
    prefs: Prefs,
    landscape: Boolean,
    modifier: Modifier,
) {
    val hudAnn = buildAnnotatedString {
        for (sg in st.hud) {
            if (sg.c != null) withStyle(SpanStyle(color = Color(sg.c))) { append(sg.t) } else append(sg.t)
        }
    }
    Screen(modifier = modifier.fillMaxHeight()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 6.dp)) {
            if (landscape) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(def.name, color = inkOf(def.id), fontSize = 12.sp, fontFamily = Z.Term)
                    Text(hudAnn, color = Z.Foreground, fontSize = 11.sp, fontFamily = Z.Term, modifier = Modifier.weight(1f), maxLines = 1)
                }
            } else {
                Text(def.name, color = inkOf(def.id), fontSize = 12.sp, fontFamily = Z.Term, modifier = Modifier.padding(start = 6.dp, top = 2.dp))
                Text(hudAnn, color = Z.Foreground, fontSize = 11.sp, fontFamily = Z.Term, modifier = Modifier.padding(start = 6.dp, top = 2.dp, bottom = 6.dp))
            }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                // Torzításmentes: a rács az eredeti oldalarányával tölti ki a területet.
                val cap = 1.0f
                val h0 = minOf(maxHeight, maxWidth / st.aspect * cap)
                val w0 = minOf(maxWidth, h0 * (st.aspect * cap))
                GridCanvas(
                    holder = holder,
                    modifier = Modifier
                        .size(w0, h0)
                        .onSizeChanged { st.canvasW = it.width.toFloat() }
                        .pointerInput(def) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                down.consume()
                                val gm = st.game ?: return@awaitEachGesture
                                if (st.phase == Phase.OVER) { st.phase = Phase.PLAY; st.run += 1; return@awaitEachGesture }
                                if (st.phase == Phase.SETUP) { st.phase = Phase.PLAY; gm.start(); return@awaitEachGesture }
                                val w = size.width.toFloat()
                                val h = size.height.toFloat()
                                val cols = gm.W + 2
                                var lastX = down.position.x / w * cols - 1f
                                val side = if (down.position.x < w / 2) -1 else 1
                                if (gm.usesTapAt) {
                                    gm.tapAt(floor(lastX).toInt(), floor(down.position.y / h * (gm.H + 2)).toInt())
                                } else {
                                    gm.tap(floor(lastX).toInt(), side)
                                }
                                while (true) {
                                    val ev = awaitPointerEvent()
                                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                    if (ch.changedToUpIgnoreConsumed()) break
                                    if (st.phase == Phase.PLAY) {
                                        val col = ch.position.x / w * cols - 1f
                                        val dx = col - lastX
                                        if (abs(dx) >= 1f) { gm.drag(dx.toDouble()); lastX = col }
                                    }
                                    ch.consume()
                                }
                            }
                        },
                )
                // Beállítások (csak az indítás előtti képernyőn): a rács alsó részére kerül
                if (st.phase == Phase.SETUP && def.options.isNotEmpty()) {
                    Column(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(Z.Background.copy(alpha = 0.93f))
                            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for (d in def.options) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    "${d.label}:", color = Z.MutedFg, fontSize = 12.sp, fontFamily = Z.Term,
                                    modifier = Modifier.width(64.dp).padding(top = 8.dp),
                                )
                                for (c in d.choices) {
                                    val chosen = st.opts[d.key] == c.value
                                    val bs = RoundedCornerShape(6.dp)
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 32.dp)
                                            .clip(bs)
                                            .background(Z.Background)
                                            .border(2.dp, if (chosen) Z.Primary else Z.Border, bs)
                                            .clickable {
                                                prefs.setOpt(def.id, d.key, c.value)
                                                st.opts = st.opts + (d.key to c.value)
                                            }
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            c.label, fontSize = 12.sp, fontFamily = Z.Term,
                                            color = if (c.color != null) Color(c.color) else Z.Foreground,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MemoryScreen(
    def: GameDef,
    st: PlayerState,
    holder: GridHolder,
    onCard: (Int, Int) -> Unit,
    onSize: (String) -> Unit,
    onColor: (String) -> Unit,
    landscape: Boolean,
    modifier: Modifier,
) {
    val gm = st.game as? Memory
    Screen(modifier = modifier.fillMaxHeight()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp)) {
            val hudAnn = buildAnnotatedString {
                for (sg in st.hud) {
                    if (sg.c != null) withStyle(SpanStyle(color = Color(sg.c))) { append(sg.t) } else append(sg.t)
                }
            }
            if (landscape) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(def.name, color = inkOf(def.id), fontSize = 12.sp, fontFamily = Z.Term)
                    Text(hudAnn, color = Z.Foreground, fontSize = 11.sp, fontFamily = Z.Term, modifier = Modifier.weight(1f), maxLines = 1)
                }
                Spacer(Modifier.height(8.dp))
            } else {
                Text(def.name, color = inkOf(def.id), fontSize = 12.sp, fontFamily = Z.Term)
                Text(hudAnn, color = Z.Foreground, fontSize = 11.sp, fontFamily = Z.Term, modifier = Modifier.padding(top = 4.dp, bottom = 8.dp))
            }
            // Pályaméret (oszlop×sor)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val current = st.opts["size"] ?: MEMORY_DEFAULT_SIZE
                for (c in def.options.firstOrNull { it.key == "size" }?.choices.orEmpty()) {
                    val chosen = current == c.value
                    val bs = RoundedCornerShape(6.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(32.dp)
                            .clip(bs)
                            .background(if (chosen) Z.Secondary else Z.Background)
                            .border(2.dp, if (chosen) Z.Primary else Z.Border, bs)
                            .clickable { onSize(c.value) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            memorySizeLabel(c.value), color = if (chosen) Z.Foreground else Z.MutedFg,
                            fontSize = 12.sp, fontFamily = Z.Term, fontWeight = FontWeight.Medium, maxLines = 1,
                        )
                    }
                }
            }
            def.options.firstOrNull { it.key == "color" }?.let { ColorRow(it, st.opts["color"], onColor, Modifier.padding(top = 8.dp)) }
            Box(Modifier.weight(1f).fillMaxWidth().padding(top = 10.dp)) {
                if (gm != null) {
                    MemoryBoard(gm, holder, onCard, Modifier.fillMaxSize())
                    if (st.phase == Phase.OVER || gm.over) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            val ps = RoundedCornerShape(16.dp)
                            Column(
                                modifier = Modifier
                                    .clip(ps)
                                    .background(Z.Background.copy(alpha = 0.9f))
                                    .border(2.dp, Z.Primary, ps)
                                    .padding(horizontal = 22.dp, vertical = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text("KÉSZ!", color = Z.Foreground, fontSize = 22.sp, fontFamily = Z.Term, fontWeight = FontWeight.Bold)
                                Text("Koppints az új játékhoz", color = Z.MutedFg, fontSize = 12.sp, fontFamily = Z.Term)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Színválasztó pöttyök (a játék indítása előtt). */
@Composable
private fun ColorRow(d: OptDef, current: String?, onPick: (String) -> Unit, modifier: Modifier = Modifier) {
    val cur = current?.takeIf { it.isNotEmpty() } ?: d.choices.firstOrNull()?.value
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("${d.label}:", color = Z.MutedFg, fontSize = 12.sp, fontFamily = Z.Term)
        for (c in d.choices) {
            val chosen = cur == c.value
            Box(
                Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color(c.color ?: 0xFFFFFFFF.toInt()))
                    .border(if (chosen) 3.dp else 1.dp, if (chosen) Z.Foreground else Z.Border, CircleShape)
                    .clickable { onPick(c.value) },
            )
        }
    }
}

@Composable
private fun PinballScreen(
    def: GameDef,
    st: PlayerState,
    holder: GridHolder,
    onHold: (Int, Boolean) -> Unit,
    onColor: (String) -> Unit,
    landscape: Boolean,
    modifier: Modifier,
) {
    val gm = st.game as? Pinball
    Screen(modifier = modifier.fillMaxHeight()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp)) {
            val hudAnn = buildAnnotatedString {
                for (sg in st.hud) {
                    if (sg.c != null) withStyle(SpanStyle(color = Color(sg.c))) { append(sg.t) } else append(sg.t)
                }
            }
            if (landscape) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(def.name, color = inkOf(def.id), fontSize = 12.sp, fontFamily = Z.Term)
                    Text(hudAnn, color = Z.Foreground, fontSize = 11.sp, fontFamily = Z.Term, modifier = Modifier.weight(1f), maxLines = 1)
                }
                Spacer(Modifier.height(6.dp))
            } else {
                Text(def.name, color = inkOf(def.id), fontSize = 12.sp, fontFamily = Z.Term)
                Text(hudAnn, color = Z.Foreground, fontSize = 11.sp, fontFamily = Z.Term, modifier = Modifier.padding(top = 4.dp, bottom = 6.dp))
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (gm != null) {
                    PinballBoard(gm, holder, onHold, Modifier.fillMaxSize())
                    val setup = st.phase == Phase.SETUP
                    val over = st.phase == Phase.OVER
                    if (setup || over) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            val ps = RoundedCornerShape(16.dp)
                            Column(
                                modifier = Modifier
                                    .clip(ps)
                                    .background(Z.Background.copy(alpha = 0.9f))
                                    .border(2.dp, Z.Primary, ps)
                                    .padding(horizontal = 22.dp, vertical = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (over) {
                                    Text("JÁTÉK VÉGE", color = Z.Foreground, fontSize = 22.sp, fontFamily = Z.Term, fontWeight = FontWeight.Bold)
                                    Text("PONT: ${gm.score.toInt()}", color = Z.Accent, fontSize = 16.sp, fontFamily = Z.Term)
                                    Text("Koppints az új játékhoz", color = Z.MutedFg, fontSize = 12.sp, fontFamily = Z.Term)
                                } else {
                                    Text("FLIPPER", color = Z.Foreground, fontSize = 22.sp, fontFamily = Z.Term, fontWeight = FontWeight.Bold)
                                    Text("Bal / jobb oldal = flipper", color = Z.MutedFg, fontSize = 12.sp, fontFamily = Z.Term)
                                    Text("Indítás: tartsd lenyomva, engedd el", color = Z.MutedFg, fontSize = 12.sp, fontFamily = Z.Term)
                                    def.options.firstOrNull { it.key == "color" }?.let { ColorRow(it, st.opts["color"], onColor, Modifier.padding(top = 4.dp)) }
                                    Text("Koppints a kezdéshez", color = Z.Primary, fontSize = 13.sp, fontFamily = Z.Term)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Frissítés (OTA) ablak
// ---------------------------------------------------------------------------------------------

@Composable
private fun UpdateOverlay(vm: UpdateViewModel, onInstall: (File) -> Unit) {
    val st by vm.state.collectAsState()
    val info = st.info ?: return
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC060410))
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center,
    ) {
        val shape = RoundedCornerShape(20.dp)
        Column(
            modifier = Modifier
                .widthIn(max = 340.dp)
                .padding(24.dp)
                .clip(shape)
                .background(Z.Card)
                .border(3.dp, Z.Primary, shape)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                "Új frissítés elérhető", color = Z.Foreground, fontSize = 22.sp, fontFamily = Z.Term,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
            )
            Text(info.versionName, color = Z.MutedFg, fontSize = 13.sp, fontFamily = Z.Term, textAlign = TextAlign.Center)
            if (st.stage == 1) {
                Text("Letöltés… ${st.progress}%", color = Z.Foreground, fontSize = 18.sp, fontFamily = Z.Term)
                Box(Modifier.fillMaxWidth().height12().clip(RoundedCornerShape(6.dp)).background(Z.Secondary)) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(st.progress / 100f).background(Z.Primary))
                }
            } else {
                if (st.stage == 3) {
                    Text("Nem sikerült letölteni. Próbáld újra!", color = Z.Foreground, fontSize = 14.sp, fontFamily = Z.Term, textAlign = TextAlign.Center)
                }
                if (st.stage == 2) {
                    Text("A telepítés elindult. Hagyd jóvá a megjelenő ablakban.", color = Z.Foreground, fontSize = 14.sp, fontFamily = Z.Term, textAlign = TextAlign.Center)
                }
                UpdateButton(if (st.stage == 2) "Telepítés újra" else "Letöltés", Z.Primary, Z.PrimaryFg) { vm.start(onInstall) }
                UpdateButton("Később", Z.Secondary, Z.Foreground) { vm.dismiss() }
            }
        }
    }
}

private fun Modifier.height12(): Modifier = this.heightIn(min = 12.dp, max = 12.dp)

@Composable
private fun UpdateButton(label: String, bg: Color, fg: Color, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = fg, fontSize = 16.sp, fontFamily = Z.Term, fontWeight = FontWeight.Bold)
    }
}
