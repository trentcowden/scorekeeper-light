package com.trentcowden.scorekeeper

import kotlin.test.Test
import kotlin.test.assertEquals

class GameTest {
    @Test fun newGameStartsEveryoneAtStartingValue() {
        assertEquals(listOf(40, 40, 40, 40), Game(players = 4, startingValue = 40).scores)
    }

    @Test fun adjustChangesOnlyThatPlayer() {
        val g = Game(players = 3, startingValue = 20).adjust(1, -3).adjust(2, 1)
        assertEquals(listOf(20, 17, 21), g.scores)
    }

    @Test fun adjustIgnoresUnknownPlayerAndClamps() {
        val g = Game(players = 2, startingValue = 20)
        assertEquals(g, g.adjust(5, 1))
        assertEquals(Game.MIN_SCORE, Game(2, 20, listOf(Game.MIN_SCORE, 20)).adjust(0, -1).scores[0])
    }

    @Test fun lifeCanGoNegative() {
        assertEquals(-1, Game(players = 2, startingValue = 1).adjust(0, -2).scores[0])
    }

    @Test fun scoreGamesCanStartAtZero() {
        assertEquals(Game(2, 0, listOf(3, 0)), Game.restore(2, 0, "3,0"))
        assertEquals(listOf(0, 0), Game(players = 2, startingValue = 0).scores)
    }

    @Test fun restartKeepsSettings() {
        val g = Game(players = 4, startingValue = 40).adjust(0, -10).restart()
        assertEquals(Game(players = 4, startingValue = 40), g)
    }

    @Test fun newSettingsStartFresh() {
        val g = Game(players = 2, startingValue = 20).adjust(0, -5).withSettings(4, 40)
        assertEquals(listOf(40, 40, 40, 40), g.scores)
    }

    @Test fun restoreRoundTrips() {
        val g = Game(players = 3, startingValue = 30).adjust(0, -4).adjust(2, 7)
        assertEquals(g, Game.restore(g.players, g.startingValue, Game.encodeScores(g.scores)))
    }

    @Test fun restoreFallsBackOnBadData() {
        assertEquals(Game(), Game.restore(null, null, null))
        assertEquals(Game(4, 40), Game.restore(4, 40, "40,40"))      // wrong count
        assertEquals(Game(2, 20), Game.restore(2, 20, "20,abc"))     // garbage
        assertEquals(Game(2, 20, listOf(1, 2)), Game.restore(9, -5, "1,2")) // out-of-range settings
    }
}
