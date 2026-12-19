package hu.zenith.gamebox.game

/** A memória kártyák lapos (kitöltött) alakzatai, egységkoordinátákban (-1..1, y lefelé). A fájl generált. */
object MemoryShapes {
    /** kind: 0 = kör (cx, cy, r), 1 = sokszög (x0, y0, x1, y1, ...); cut = a lap színével rajzolt kivágás. */
    class Op(val kind: Int, val data: FloatArray, val cut: Boolean)

    val shapes: List<List<Op>> = listOf(
        listOf( // kor
            Op(0, floatArrayOf(0f, 0f, 0.95f), false),
        ),
        listOf( // negyzet
            Op(1, floatArrayOf(-0.85f, -0.85f, 0.85f, -0.85f, 0.85f, 0.85f, -0.85f, 0.85f), false),
        ),
        listOf( // haromszog
            Op(1, floatArrayOf(0f, -1f, 1f, 0.8f, -1f, 0.8f), false),
        ),
        listOf( // rombusz
            Op(1, floatArrayOf(0f, -1f, 0.78f, 0f, 0f, 1f, -0.78f, 0f), false),
        ),
        listOf( // csillag
            Op(1, floatArrayOf(0f, -1f, 0.247f, -0.34f, 0.951f, -0.309f, 0.399f, 0.13f, 0.588f, 0.809f, 0f, 0.42f, -0.588f, 0.809f, -0.399f, 0.13f, -0.951f, -0.309f, -0.247f, -0.34f), false),
        ),
        listOf( // szív
            Op(1, floatArrayOf(0f, -0.244f, 0.001f, -0.256f, 0.007f, -0.289f, 0.023f, -0.34f, 0.053f, -0.404f, 0.099f, -0.472f, 0.161f, -0.538f, 0.24f, -0.594f, 0.333f, -0.633f, 0.435f, -0.651f, 0.541f, -0.644f, 0.646f, -0.613f, 0.742f, -0.559f, 0.825f, -0.485f, 0.888f, -0.395f, 0.928f, -0.293f, 0.941f, -0.185f, 0.928f, -0.075f, 0.888f, 0.034f, 0.825f, 0.141f, 0.742f, 0.243f, 0.646f, 0.342f, 0.541f, 0.436f, 0.435f, 0.527f, 0.333f, 0.615f, 0.24f, 0.7f, 0.161f, 0.78f, 0.099f, 0.854f, 0.053f, 0.919f, 0.023f, 0.974f, 0.007f, 1.016f, 0.001f, 1.041f, 0f, 1.05f, -0.001f, 1.041f, -0.007f, 1.016f, -0.023f, 0.974f, -0.053f, 0.919f, -0.099f, 0.854f, -0.161f, 0.78f, -0.24f, 0.7f, -0.333f, 0.615f, -0.435f, 0.527f, -0.541f, 0.436f, -0.646f, 0.342f, -0.742f, 0.243f, -0.825f, 0.141f, -0.888f, 0.034f, -0.928f, -0.075f, -0.941f, -0.185f, -0.928f, -0.293f, -0.888f, -0.395f, -0.825f, -0.485f, -0.742f, -0.559f, -0.646f, -0.613f, -0.541f, -0.644f, -0.435f, -0.651f, -0.333f, -0.633f, -0.24f, -0.594f, -0.161f, -0.538f, -0.099f, -0.472f, -0.053f, -0.404f, -0.023f, -0.34f, -0.007f, -0.289f, -0.001f, -0.256f), false),
        ),
        listOf( // plusz
            Op(1, floatArrayOf(-0.34f, -1f, 0.34f, -1f, 0.34f, -0.34f, 1f, -0.34f, 1f, 0.34f, 0.34f, 0.34f, 0.34f, 1f, -0.34f, 1f, -0.34f, 0.34f, -1f, 0.34f, -1f, -0.34f, -0.34f, -0.34f), false),
        ),
        listOf( // hatszog
            Op(1, floatArrayOf(1f, 0f, 0.5f, 0.866f, -0.5f, 0.866f, -1f, 0f, -0.5f, -0.866f, 0.5f, -0.866f), false),
        ),
        listOf( // otszog
            Op(1, floatArrayOf(0f, -1f, 0.951f, -0.309f, 0.588f, 0.809f, -0.588f, 0.809f, -0.951f, -0.309f), false),
        ),
        listOf( // gyuru
            Op(0, floatArrayOf(0f, 0f, 0.95f), false),
            Op(0, floatArrayOf(0f, 0f, 0.48f), true),
        ),
        listOf( // hold
            Op(0, floatArrayOf(0f, 0f, 0.95f), false),
            Op(0, floatArrayOf(0.42f, -0.1f, 0.8f), true),
        ),
        listOf( // villam
            Op(1, floatArrayOf(0.2f, -1f, -0.58f, 0.12f, -0.06f, 0.12f, -0.22f, 1f, 0.58f, -0.2f, 0.06f, -0.2f), false),
        ),
        listOf( // nyil
            Op(1, floatArrayOf(-1f, -0.3f, 0.1f, -0.3f, 0.1f, -0.8f, 1f, 0f, 0.1f, 0.8f, 0.1f, 0.3f, -1f, 0.3f), false),
        ),
        listOf( // szikra
            Op(1, floatArrayOf(0f, -1f, 0.198f, -0.198f, 1f, 0f, 0.198f, 0.198f, 0f, 1f, -0.198f, 0.198f, -1f, 0f, -0.198f, -0.198f), false),
        ),
        listOf( // csepp
            Op(0, floatArrayOf(0f, 0.3f, 0.62f), false),
            Op(1, floatArrayOf(0f, -1f, -0.55f, 0.03f, 0.55f, 0.03f), false),
        ),
        listOf( // felkor
            Op(1, floatArrayOf(-1f, 0.5f, -0.997f, 0.422f, -0.988f, 0.344f, -0.972f, 0.267f, -0.951f, 0.191f, -0.924f, 0.117f, -0.891f, 0.046f, -0.853f, -0.022f, -0.809f, -0.088f, -0.76f, -0.149f, -0.707f, -0.207f, -0.649f, -0.26f, -0.588f, -0.309f, -0.522f, -0.353f, -0.454f, -0.391f, -0.383f, -0.424f, -0.309f, -0.451f, -0.233f, -0.472f, -0.156f, -0.488f, -0.078f, -0.497f, 0f, -0.5f, 0.078f, -0.497f, 0.156f, -0.488f, 0.233f, -0.472f, 0.309f, -0.451f, 0.383f, -0.424f, 0.454f, -0.391f, 0.522f, -0.353f, 0.588f, -0.309f, 0.649f, -0.26f, 0.707f, -0.207f, 0.76f, -0.149f, 0.809f, -0.088f, 0.853f, -0.022f, 0.891f, 0.046f, 0.924f, 0.117f, 0.951f, 0.191f, 0.972f, 0.267f, 0.988f, 0.344f, 0.997f, 0.422f, 1f, 0.5f), false),
        ),
        listOf( // kereszt
            Op(1, floatArrayOf(0.495f, -0.919f, 0.919f, -0.495f, 0.424f, 0f, 0.919f, 0.495f, 0.495f, 0.919f, 0f, 0.424f, -0.495f, 0.919f, -0.919f, 0.495f, -0.424f, 0f, -0.919f, -0.495f, -0.495f, -0.919f, 0f, -0.424f), false),
        ),
        listOf( // pacman
            Op(0, floatArrayOf(0f, 0f, 0.95f), false),
            Op(1, floatArrayOf(0f, 0f, 1.4f, -0.62f, 1.4f, 0.62f), true),
        ),
    )

    val COUNT: Int = shapes.size
}
