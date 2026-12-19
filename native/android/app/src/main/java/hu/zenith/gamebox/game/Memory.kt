package hu.zenith.gamebox.game

import kotlin.math.max
import kotlin.math.roundToInt

/** Választható pályaméretek: oszlop×sor (mindegyik páros lapszámú). */
val MEMORY_SIZES: List<String> = listOf("2x3", "3x4", "4x4", "4x5", "5x6", "6x6")
const val MEMORY_DEFAULT_SIZE = "4x4"

fun memorySizeLabel(v: String): String = v.replace('x', '×')

private fun parseSize(o: GameOpts): Pair<Int, Int> {
    val v = o.opts["size"]?.takeIf { it in MEMORY_SIZES } ?: MEMORY_DEFAULT_SIZE
    val p = v.split('x')
    return (p[0].toInt()) to (p[1].toInt())
}

/**
 * Memória (párkereső). A lapokat a felület saját vászonra rajzolja (customBoard), a játék csak az állapotot adja:
 * W = oszlopok, H = sorok száma.
 */
class Memory(o: GameOpts) : TermGame(parseSize(o).first, parseSize(o).second) {
    private val best = o.best
    val backColor: Int = charColorOf(o, "#6a4bd6")
    val cols: Int = W
    val rows: Int = H
    private val count = cols * rows
    private val pairs = count / 2

    /** A pár sorszáma (0 until pairs) laponként. */
    private val deck: IntArray = (0 until pairs).flatMap { listOf(it, it) }.shuffled().toIntArray()

    /** Párhoz tartozó alakzat: minden játékban más, véletlen kiválasztás a 18-ból. */
    private val kinds: List<Int> = (0 until MemoryShapes.COUNT).shuffled().take(pairs)

    private val shown = BooleanArray(count)
    private val done = BooleanArray(count)
    private val flip = FloatArray(count)
    private var open = ArrayList<Int>()
    private var wait = 0
    var cursor = 0
        private set
    private var moves = 0

    override val customBoard: Boolean = true

    override var score: Double
        get() = max(0, 100 - (16.0 / pairs * moves).roundToInt()).toDouble()
        set(_) {}

    // --- a rajzoló által olvasott állapot ---
    fun cardFlip(i: Int): Float = flip[i]
    fun cardShape(i: Int): Int = kinds[deck[i]]
    fun cardColor(i: Int): Int = deck[i]
    fun cardDone(i: Int): Boolean = done[i]

    private fun flipCard(i: Int) {
        if (i < 0 || i >= count) return
        if (wait != 0 || done[i] || shown[i]) return
        shown[i] = true; open.add(i)
        if (open.size == 2) {
            moves++
            val a = open[0]
            val b = open[1]
            if (deck[a] == deck[b]) {
                done[a] = true; done[b] = true; open = ArrayList()
                if (done.all { it }) over = true
            } else wait = 40
        }
    }

    override fun delay(): Double = 16.0

    override fun dir(dx: Int, dy: Int) {
        cursor = ((cursor / cols + dy + rows) % rows) * cols + ((cursor % cols) + dx + cols) % cols
    }

    override fun press() { flipCard(cursor) }

    override val usesTapAt: Boolean = true

    /** A felület kártya-koordinátát ad (oszlop, sor), nem rácscellát. */
    override fun tapAt(col: Int, row: Int) {
        if (col in 0 until cols && row in 0 until rows) { cursor = row * cols + col; flipCard(cursor) }
    }

    override fun tick() {
        if (wait != 0) {
            wait--
            if (wait == 0) { for (i in open) shown[i] = false; open = ArrayList() }
        }
        for (i in 0 until count) {
            val target = if (shown[i] || done[i]) 1f else 0f
            val f = flip[i]
            flip[i] = if (f < target) minOf(target, f + 0.13f) else if (f > target) maxOf(target, f - 0.13f) else f
        }
    }

    override fun draw(g: Grid) {}

    override fun hud(): List<Seg> {
        val s = score.toInt()
        return if (!started) listOf(Seg(" Válassz méretet, majd koppints egy lapra!", HUD_COLOR))
        else listOf(Seg(" LÉPÉS: $moves   PONT: $s   BEST: ${max(best, s)}", HUD_COLOR))
    }

    private companion object {
        val HUD_COLOR = hex("#ffd7ff")
    }
}
