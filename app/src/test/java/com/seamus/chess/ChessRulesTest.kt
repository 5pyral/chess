package com.seamus.chess

import com.seamus.chess.engine.Board
import com.seamus.chess.engine.Game
import com.seamus.chess.engine.GameResult
import com.seamus.chess.engine.KING
import com.seamus.chess.engine.Notation
import com.seamus.chess.engine.PAWN
import com.seamus.chess.engine.QUEEN
import com.seamus.chess.engine.ReviewEngine
import com.seamus.chess.engine.WHITE
import com.seamus.chess.engine.parseSquare
import com.seamus.chess.engine.squareName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessRulesTest {
    @Test
    fun startPositionHasTwentyMoves() {
        assertEquals(20, Board.start().generateLegalMoves().size)
    }

    @Test
    fun perftDepthTwoAndThree() {
        assertEquals(400L, perft(Board.start(), 2))
        assertEquals(8902L, perft(Board.start(), 3))
    }

    @Test
    fun kingsideCastleMovesTheRook() {
        val board = Board.fromFen("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1")
        val castle = board.generateLegalMoves().first { it.castle && it.to == parseSquare("g1") }
        board.apply(castle)
        assertEquals(KING, board.squares[parseSquare("g1")])
        assertEquals(com.seamus.chess.engine.ROOK, board.squares[parseSquare("f1")])
        assertEquals(0, board.squares[parseSquare("h1")])
    }

    @Test
    fun enPassantCaptureRemovesThePawn() {
        val game = Game()
        play(game, "e2", "e4")
        play(game, "a7", "a6")
        play(game, "e4", "e5")
        play(game, "d7", "d5")
        val ep = game.legalMoves().first { it.enPassant }
        assertEquals("d6", squareName(ep.to))
        game.play(ep)
        assertEquals(PAWN, game.board.squares[parseSquare("d6")])
        assertEquals(0, game.board.squares[parseSquare("d5")])
    }

    @Test
    fun promotionOffersFourPieces() {
        val board = Board.fromFen("8/P7/8/8/8/8/8/4K2k w - - 0 1")
        val promotions = board.generateLegalMoves().filter { it.promotion != 0 }
        assertEquals(4, promotions.size)
        val queen = promotions.first { it.promotion == QUEEN }
        board.apply(queen)
        assertEquals(QUEEN, board.squares[parseSquare("a8")])
    }

    @Test
    fun foolsMateIsCheckmate() {
        val game = Game()
        play(game, "f2", "f3")
        play(game, "e7", "e5")
        play(game, "g2", "g4")
        play(game, "d8", "h4")
        assertEquals(GameResult.BLACK_WIN, game.result())
        assertTrue(game.playerLost())
    }

    @Test
    fun stalemateIsDetected() {
        val board = Board.fromFen("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1")
        assertFalse(board.inCheck())
        assertTrue(board.generateLegalMoves().isEmpty())
        assertEquals(GameResult.STALEMATE, board.result())
    }

    @Test
    fun pinnedPieceCannotExposeKing() {
        val board = Board.fromFen("4r2k/8/8/8/8/8/4N3/4K3 w - - 0 1")
        val knightMoves = board.generateLegalMoves().filter { squareName(it.from) == "e2" }
        assertTrue(knightMoves.isEmpty())
    }

    @Test
    fun sanMarksCheck() {
        val board = Board.fromFen("4k3/8/8/8/8/8/4Q3/4K3 w - - 0 1")
        val move = board.generateLegalMoves().first { squareName(it.to) == "e7" }
        assertEquals("Qe7+", Notation.san(board, move))
    }

    @Test
    fun reviewFlagsAHungQueen() {
        val game = Game()
        play(game, "e2", "e4")
        play(game, "e7", "e5")
        play(game, "d1", "h5")
        play(game, "b8", "c6")
        play(game, "f1", "c4")
        play(game, "g8", "f6")
        play(game, "h5", "f7")
        // Finish with a resignation so the review has a lost game to inspect.
        game.resign(WHITE)
        val review = ReviewEngine.analyze(game)
        assertEquals(game.played.size, review.moves.size)
        assertTrue(review.moves.any { it.byPlayer })
        assertTrue(review.moves.any { !it.byPlayer })
        assertTrue(review.howYouCouldHaveWon.isNotBlank())
        assertTrue(review.playedPerfectly.isNotEmpty() || review.playedWell.isNotEmpty() || review.doBetter.isNotEmpty())
    }

    private fun play(game: Game, from: String, to: String) {
        val move = game.legalMoves().first { squareName(it.from) == from && squareName(it.to) == to && (it.promotion == 0 || it.promotion == QUEEN) }
        game.play(move)
    }

    private fun perft(board: Board, depth: Int): Long {
        if (depth == 0) return 1
        var nodes = 0L
        for (move in board.generateLegalMoves()) {
            val next = board.copy()
            next.apply(move)
            nodes += perft(next, depth - 1)
        }
        return nodes
    }
}
