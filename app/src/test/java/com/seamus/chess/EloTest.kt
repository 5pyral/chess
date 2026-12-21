package com.seamus.chess

import com.seamus.chess.engine.Board
import com.seamus.chess.engine.Elo
import com.seamus.chess.engine.Game
import com.seamus.chess.engine.PAWN
import com.seamus.chess.engine.moveFromUci
import com.seamus.chess.engine.parseSquare
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EloTest {
    @Test
    fun eloStartsAtEightHundredAndMovesTowardTheResult() {
        assertEquals(800, Elo.START)
        val afterWin = Elo.next(800, Elo.botRating(32), 1.0, 0)
        val afterLoss = Elo.next(800, Elo.botRating(32), 0.0, 0)
        assertTrue(afterWin > 800)
        assertTrue(afterLoss < 800)
        assertEquals(976, Elo.botRating(32))
        assertEquals(2200, Elo.botRating(100))
        assertEquals(2560, Elo.botRating(120))
    }

    @Test
    fun kingJamesIsStrongerThanEveryOtherBotAndCoach() {
        val jamesBot = com.seamus.chess.engine.Bots.named.first { it.id == "james" }
        val grandmaster = com.seamus.chess.engine.Bots.named.first { it.id == "grandmaster" }
        val jamesStrength = com.seamus.chess.engine.Bots.strengthFor(jamesBot.level)
        val grandmasterStrength = com.seamus.chess.engine.Bots.strengthFor(grandmaster.level)
        assertTrue(jamesBot.level > grandmaster.level)
        assertTrue(com.seamus.chess.engine.Bots.named.all { it.id == "james" || it.level < jamesBot.level })
        assertTrue(jamesStrength.depth > grandmasterStrength.depth)
        assertTrue(jamesStrength.timeMs > grandmasterStrength.timeMs)
        assertEquals(0.0, jamesStrength.randomChance, 0.0)
        assertEquals(0, jamesStrength.slackCp)
        val jamesCoach = com.seamus.chess.engine.Coaches.byId("james")
        assertTrue(com.seamus.chess.engine.Coaches.all.all { it.id == "james" || it.level < jamesCoach.level })
        val jamesHint = com.seamus.chess.engine.Coaches.hintLimits(jamesCoach)
        com.seamus.chess.engine.Coaches.all.filter { it.id != "james" }.forEach { coach ->
            val limits = com.seamus.chess.engine.Coaches.hintLimits(coach)
            assertTrue(jamesHint.maxDepth > limits.maxDepth)
            assertTrue(jamesHint.timeMs > limits.timeMs)
        }
    }

    @Test
    fun captureRemovesTheTakenPieceImmediately() {
        val game = Game()
        game.play(game.board.moveFromUci("e2e4")!!)
        game.play(game.board.moveFromUci("d7d5")!!)
        val capture = game.board.moveFromUci("e4d5")!!
        game.play(capture)
        assertEquals(0, game.board.squares[parseSquare("e4")])
        assertEquals(PAWN, game.board.squares[parseSquare("d5")])
        assertEquals(listOf("e2e4", "d7d5", "e4d5"), game.uciMoves())
        assertEquals(20, Board.start().generateLegalMoves().size)
    }
}
