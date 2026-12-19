package hu.zenith.gamebox.game

import android.graphics.Color
import kotlin.math.floor
import kotlin.random.Random

/** Terminál-cellás rács: az eredeti shell (ANSI) grafika natív megfelelője. */

const val CW = 12
const val CH = 24

fun hex(s: String): Int = Color.parseColor(s)

/** Szín átlátszósággal (a: 0..1). */
/** Közös karakterszín-paletta: az első elem az adott játék alapszíne. */
val CHAR_COLORS: List<String> = listOf("#ffd23f", "#ff5f5f", "#5fd7ff", "#6bd96b", "#af87ff", "#ff8fd1")

fun charColorList(default: String): List<String> = listOf(default) + CHAR_COLORS.filter { !it.equals(default, true) }

fun shade(c: Int, toward: Int, f: Float): Int {
    val k = f.coerceIn(0f, 1f)
    val r = ((c shr 16 and 255) + ((toward shr 16 and 255) - (c shr 16 and 255)) * k).toInt()
    val g = ((c shr 8 and 255) + ((toward shr 8 and 255) - (c shr 8 and 255)) * k).toInt()
    val b = ((c and 255) + ((toward and 255) - (c and 255)) * k).toInt()
    return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
}
fun darker(c: Int, f: Float) = shade(c, 0xFF000000.toInt(), f)
fun lighter(c: Int, f: Float) = shade(c, 0xFFFFFFFF.toInt(), f)

fun charColorOf(o: GameOpts, default: String): Int = hex(o.opts["color"]?.takeIf { it.isNotEmpty() } ?: default)

fun colorOpt(default: String): OptDef = OptDef("color", "Color", charColorList(default).map { OptChoice(it, "██", hex(it)) })

fun alphaOf(c: Int, a: Float): Int = ((255 * a.coerceIn(0f, 1f)).toInt() shl 24) or (c and 0x00ffffff)

val WHITE_I: Int = hex("#ffffff")
val BLACK_I: Int = hex("#000000")

class Cell(
    var ch: String = " ",
    var fg: Int = WHITE_I,
    var bg: Int = BLACK_I,
    var wide: Boolean = false,
    var ox: Float = 0f,
    var oy: Float = 0f,
)

/** HUD-szakasz: szöveg és (opcionális) szín. null szín = alapértelmezett szövegszín. */
data class Seg(val t: String, val c: Int? = null)

private fun isWide(cp: Int): Boolean = cp >= 0x1f000

private fun cpString(cp: Int): String = String(Character.toChars(cp))

fun cpCount(s: String): Int = s.codePointCount(0, s.length)

fun String.rep(n: Int): String = if (n <= 0) "" else this.repeat(n)

/** Átlátszó cellaháttér: ilyenkor a téma háttere látszik. */
const val TRANSPARENT = 0

/**
 * Vektoros elem a rács fölött. Koordináták a belső mező cellaegységeiben (x oszlop, y sor).
 * kind: 0 függőlegesen domború téglalap, 1 vízszintesen domború (henger), 2 ellipszis, 3 háromszög, 4 sima téglalap.
 */
class Shape(val kind: Int, val color: Int, val f: FloatArray, val glow: Float = 0f)

class Grid(val cols: Int, val rows: Int, bg: Int = BLACK_I) {
    val cells: Array<Array<Cell>> = Array(rows) { Array(cols) { Cell(" ", WHITE_I, bg) } }
    val shapes = ArrayList<Shape>()

    /** A téma neve (háttér + keret), a háttér színezete és a világ görgetése (cellában) a mozgó háttérhez. */
    var theme: String = ""
    var tint: Int = 0
    var scroll: Float = 0f

    fun fill(bg: Int) {
        shapes.clear()
        for (r in cells) for (c in r) {
            c.ch = " "; c.bg = bg; c.wide = false; c.ox = 0f; c.oy = 0f
        }
    }

    fun rect(x: Number, y: Number, w: Number, h: Number, color: Int, r: Float = 6f, glow: Float = 0f, kind: Int = 0) {
        shapes.add(Shape(kind, color, floatArrayOf(x.toFloat(), y.toFloat(), w.toFloat(), h.toFloat(), r), glow))
    }

    /** Ellipszis: középpont, vízszintes sugár cellában, függőleges sugár sorban. */
    fun ell(cx: Number, cy: Number, rx: Number, ry: Number, color: Int, glow: Float = 0f) {
        shapes.add(Shape(2, color, floatArrayOf(cx.toFloat(), cy.toFloat(), rx.toFloat(), ry.toFloat()), glow))
    }

    /** Kör: a sugár cellaszélességben megadva (a sor magassága a cella kétszerese, ezt a függőleges sugár kompenzálja). */
    fun disc(cx: Number, cy: Number, r: Number, color: Int, glow: Float = 0f) {
        ell(cx, cy, r, r.toFloat() * CW / CH, color, glow)
    }

    fun tri(x1: Number, y1: Number, x2: Number, y2: Number, x3: Number, y3: Number, color: Int) {
        shapes.add(Shape(3, color, floatArrayOf(x1.toFloat(), y1.toFloat(), x2.toFloat(), y2.toFloat(), x3.toFloat(), y3.toFloat())))
    }

    /** Szöveg kiírása a rács x,y pozíciójára. Az emoji / széles karakter két cellát foglal. */
    fun put(xIn: Number, yIn: Number, str: String, fg: Int, bg: Int? = null, minX: Int = 0, maxX: Int = cols - 1) {
        val xd = xIn.toDouble()
        val yd = yIn.toDouble()
        val rx = floor(xd + 0.5)
        val ry = floor(yd + 0.5)
        val ox = (xd - rx).toFloat()
        val oy = (yd - ry).toFloat()
        var x = rx.toInt()
        val y = ry.toInt()
        if (y < 0 || y >= rows) return
        val row = cells[y]
        var i = 0
        while (i < str.length) {
            val cp = str.codePointAt(i)
            i += Character.charCount(cp)
            val wide = isWide(cp)
            if (x >= minX && x <= maxX && x >= 0 && x < cols) {
                val cell = row[x]
                cell.ch = cpString(cp); cell.fg = fg; cell.wide = wide; cell.ox = ox; cell.oy = oy
                if (bg != null) cell.bg = bg
                if (wide && x + 1 <= maxX && x + 1 < cols) {
                    val n = row[x + 1]
                    n.ch = ""; n.wide = false
                    if (bg != null) n.bg = bg
                }
            }
            x += if (wide) 2 else 1
        }
    }

    /** Zenith keret: ╔═╗ / ║ ║ / ╚═╝ egy W×H mező körül. */
    fun frame(w: Int, h: Int, side: Int, glow: Int, bg: Int) {
        fill(bg)
        put(0, 0, "╔" + "═".rep(w) + "╗", glow)
        put(0, h + 1, "╚" + "═".rep(w) + "╝", glow)
        for (y in 1..h) {
            put(0, y, "║", side)
            put(w + 1, y, "║", side)
        }
    }

    /** Témás keret: a háttér és a szegély a rajzolóban készül, a cellák átlátszóak. */
    fun themed(name: String, tintColor: Int = 0) {
        fill(TRANSPARENT)
        theme = name; tint = tintColor; scroll = 0f
    }

    /** Írás a belső mezőbe a shell 0-alapú oszlopindexével. */
    fun inner(i: Number, y: Number, str: String, fg: Int, bg: Int? = null) {
        put(i.toDouble() + 1.0, y, str, fg, bg, 1, cols - 2)
    }

    fun center(y: Number, str: String, fg: Int, w: Int) {
        inner(floor((w - cpCount(str)) / 2.0), y, str, fg)
    }
}

/** A játékok közös felülete. */
abstract class TermGame(val W: Int, val H: Int) {
    var started: Boolean = false
    var over: Boolean = false
    open var score: Double = 0.0

    abstract fun delay(): Double
    open fun start() { started = true }
    abstract fun tick()
    abstract fun draw(g: Grid)
    abstract fun hud(): List<Seg>

    /** Koppintás: belső oszlop (0-alapú) és a képernyő oldala (-1 bal / 1 jobb). */
    open fun tap(col: Int, side: Int) {}

    /** Húzás: vízszintes elmozdulás oszlopban az előző eseményhez képest. */
    open fun drag(dxCols: Double) {}

    /** Négyirányú joystick-lépés (-1/0/1). */
    open fun dir(dx: Int, dy: Int) {}

    /** Joystick-nyomás (kitérés nélkül felengedett koppintás). */
    open fun press() {}

    /** Folyamatos gombnyomás (side: -1 bal / 1 jobb; down: lenyomva / felengedve) — pl. a flippereknél. */
    open fun hold(side: Int, down: Boolean) {}

    /** Ha igaz, a vászon koppintása közvetlenül cellára (oszlop, sor) érkezik. */
    open val usesTapAt: Boolean = false

    /** Ha igaz, a játékot a felület saját vásznon rajzolja (a karakterrács nem használt). */
    open val customBoard: Boolean = false
    open fun tapAt(col: Int, row: Int) {}
}

class GameOpts(
    val best: Int,
    val opts: Map<String, String>,
    val vibrate: (Long) -> Unit,
)

fun rnd(n: Int): Int = Random.nextInt(n)

/** Másodperc (monoton óra), az eredeti performance.now()/1000 megfelelője. */
fun nowSec(): Double = System.nanoTime() / 1_000_000_000.0
