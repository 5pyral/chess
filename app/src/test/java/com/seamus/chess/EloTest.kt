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
