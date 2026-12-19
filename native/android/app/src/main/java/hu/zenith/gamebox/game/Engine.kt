package hu.zenith.gamebox.game

class OptChoice(val value: String, val label: String, val color: Int? = null)
class OptDef(val key: String, val label: String, val choices: List<OptChoice>)

class GameDef(
    val id: String,
    val name: String,
    val make: (GameOpts) -> TermGame,
    val options: List<OptDef>,
)

val GAMES: List<GameDef> = listOf(
    GameDef("bird", "ZENITH BIRD", { o -> Bird(o) }, listOf(colorOpt("#ffd23f"))),
    GameDef("dino", "ZENITH DINO", { o -> Dino(o) }, listOf(colorOpt("#6bd96b"))),
    GameDef(
        "pong", "ZENITH PONG", { o -> Pong(o) },
        listOf(
            OptDef("ball", "Ball", PONG_BALLS.map { OptChoice(it, it) }),
            OptDef("pad", "Paddle", PONG_PADS.map { OptChoice(it, "▓▓▓", hex(it)) }),
        ),
    ),
    GameDef(
        "space", "ZENITH SPACE", { o -> Space(o) },
        listOf(
            OptDef("bullet", "Bullet", SPACE_BULLETS.map { OptChoice(it.first, "|", hex(it.second)) }),
            OptDef("ship", "Ship", SPACE_SHIPS.map { OptChoice(it, it, hex("#af87ff")) }),
            colorOpt("#af87ff"),
        ),
    ),
    GameDef(
        "jump", "ZENITH JUMP", { o -> Jump(o) },
        listOf(OptDef("skin", "Block Skin", JUMP_SKINS.mapIndexed { i, c -> OptChoice((i + 1).toString(), "██", hex(c)) })),
    ),
    GameDef("snake", "ZENITH SNAKE", { o -> Snake(o) }, listOf(colorOpt("#2fd65a"))),
    GameDef(
        "memory", "ZENITH MEMORY", { o -> Memory(o) },
        listOf(OptDef("size", "Size", MEMORY_SIZES.map { OptChoice(it, memorySizeLabel(it)) }), colorOpt("#6a4bd6")),
    ),
    GameDef("flipper", "ZENITH FLIPPER", { o -> Pinball(o) }, listOf(colorOpt("#d5dcf2"))),
)
