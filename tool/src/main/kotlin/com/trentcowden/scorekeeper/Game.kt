package com.trentcowden.scorekeeper

/** A game in progress: how many players, what everyone started at, and each player's life (or score). */
data class Game(
    val players: Int = DEFAULT_PLAYERS,
    val startingValue: Int = DEFAULT_LIFE,
    val lives: List<Int> = List(players) { startingValue },
) {
    init {
        require(players in PLAYER_COUNTS) { "players must be in $PLAYER_COUNTS, was $players" }
        require(lives.size == players) { "need one life total per player" }
    }

    fun adjust(player: Int, delta: Int): Game {
        if (player !in lives.indices) return this
        val next = (lives[player] + delta).coerceIn(MIN_LIFE, MAX_LIFE)
        return copy(lives = lives.toMutableList().also { it[player] = next })
    }

    fun restart(): Game = copy(lives = List(players) { startingValue })

    /** New settings always start a fresh game. */
    fun withSettings(players: Int, startingValue: Int): Game =
        Game(players = players, startingValue = startingValue)

    companion object {
        const val DEFAULT_PLAYERS = 2
        const val DEFAULT_LIFE = 20
        val PLAYER_COUNTS = 2..4

        // Wide enough for any real game, narrow enough that the number always fits its panel.
        const val MIN_LIFE = -999
        const val MAX_LIFE = 9999
        val STARTING_VALUE_RANGE = 0..MAX_LIFE

        /** Rebuilds a saved game, falling back to a fresh one if anything doesn't add up. */
        fun restore(players: Int?, startingValue: Int?, lives: String?): Game {
            val p = players?.takeIf { it in PLAYER_COUNTS } ?: DEFAULT_PLAYERS
            val s = startingValue?.takeIf { it in STARTING_VALUE_RANGE } ?: DEFAULT_LIFE
            val l = lives?.split(',')?.map { it.trim().toIntOrNull() ?: return Game(p, s) }
            return if (l != null && l.size == p) Game(p, s, l.map { it.coerceIn(MIN_LIFE, MAX_LIFE) }) else Game(p, s)
        }

        fun encodeLives(lives: List<Int>): String = lives.joinToString(",")
    }
}
