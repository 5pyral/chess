package com.seamus.chess

import com.seamus.chess.engine.Board
import com.seamus.chess.engine.DuelSim
import com.seamus.chess.engine.Elo
import com.seamus.chess.engine.Game
import com.seamus.chess.engine.PAWN
import com.seamus.chess.engine.QUEEN
import com.seamus.chess.engine.moveFromUci
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DuelEloTest {
    @Test
    fun eloStartsAtEightHundredAndMovesTowardTheResult() {
        assertEquals(800, Elo.START)
        val afterWin = Elo.next(800, Elo.botRating(32), 1.0, 0)
        val afterLoss = Elo.next(800, Elo.botRating(32), 0.0, 0)
        assertTrue(afterWin > 800)
        assertTrue(afterLoss < 800)
        assertEquals(976, Elo.botRating(32))
        assertEquals(2200, Elo.botRating(100))
    }

    @Test
    fun failedCapturePassesTheTurnAndKeepsPieces() {
        val game = Game()
        game.play(game.board.moveFromUci("e2e4")!!)
        game.play(game.board.moveFromUci("d7d5")!!)
        val capture = game.board.moveFromUci("e4d5")!!
        game.failCapture(capture)
        assertEquals(PAWN, game.board.squares[com.seamus.chess.engine.parseSquare("e4")])
        assertEquals(-PAWN, game.board.squares[com.seamus.chess.engine.parseSquare("d5")])
        assertEquals(-1, game.board.side)
        val restored = Game()
        restored.load(game.uciMoves())
        assertEquals(game.board.fen(), restored.board.fen())
        assertTrue(game.uciMoves().last().startsWith("fail:"))
    }

    @Test
    fun duelEndsWhenAFighterFalls() {
        val sim = DuelSim(QUEEN, PAWN)
        sim.enemy.hp = 1
        sim.player.yaw = 0f
        sim.enemy.x = sim.player.x
        sim.enemy.z = sim.player.z + 1.2f
        var guard = 0
        while (!sim.over && guard < 400) {
            sim.tick(0.05f, 0f, 0f, 0f, fire = true)
            guard++
        }
        assertTrue(sim.over)
        assertTrue(sim.playerWon)
        assertFalse(sim.enemy.hp > 0)
        assertEquals(20, Board.start().generateLegalMoves().size)
    }
}
