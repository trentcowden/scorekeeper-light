package com.trentcowden.scorekeeper

/** A game in progress: how many players, what everyone started at, and each player's score (life, in Magic). */
data class Game(
    val players: Int = DEFAULT_PLAYERS,
    val startingValue: Int = DEFAULT_STARTING_VALUE,
    val scores: List<Int> = List(players) { startingValue },
) {
    init {
        require(players in PLAYER_COUNTS) { "players must be in $PLAYER_COUNTS, was $players" }
        require(scores.size == players) { "need one score per player" }
    }

    /** Whether anyone's score has moved, so starting over would lose something. */
    val inProgress: Boolean get() = scores.any { it != startingValue }

    fun adjust(player: Int, delta: Int): Game {
        if (player !in scores.indices) return this
        val next = (scores[player] + delta).coerceIn(MIN_SCORE, MAX_SCORE)
        return copy(scores = scores.toMutableList().also { it[player] = next })
    }

    fun restart(): Game = copy(scores = List(players) { startingValue })

    /** New settings always start a fresh game. */
    fun withSettings(players: Int, startingValue: Int): Game =
        Game(players = players, startingValue = startingValue)

    companion object {
        const val DEFAULT_PLAYERS = 2
        const val DEFAULT_STARTING_VALUE = 20
        val PLAYER_COUNTS = 2..4

        // Wide enough for any real game, narrow enough that the number always fits its panel.
        const val MIN_SCORE = -999
        const val MAX_SCORE = 9999
        val STARTING_VALUE_RANGE = 0..MAX_SCORE

        /** Rebuilds a saved game, falling back to a fresh one if anything doesn't add up. */
        fun restore(players: Int?, startingValue: Int?, scores: String?): Game {
            val p = players?.takeIf { it in PLAYER_COUNTS } ?: DEFAULT_PLAYERS
            val s = startingValue?.takeIf { it in STARTING_VALUE_RANGE } ?: DEFAULT_STARTING_VALUE
            val parsed = scores?.split(',')?.map { it.trim().toIntOrNull() ?: return Game(p, s) }
            return if (parsed?.size == p) Game(p, s, parsed.map { it.coerceIn(MIN_SCORE, MAX_SCORE) }) else Game(p, s)
        }

        /** Shows negatives with a real minus sign, like the − on the board. */
        fun format(number: Int): String = number.toString().replace('-', '−')

        fun encodeScores(scores: List<Int>): String = scores.joinToString(",")
    }
}
