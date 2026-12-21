package com.seamus.chess

import com.seamus.chess.engine.Board
import com.seamus.chess.engine.Coaches
import com.seamus.chess.engine.moveFromUci
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoachTest {
    @Test
    fun coachesAreOriginalNamedCharacters() {
        assertEquals(8, Coaches.all.size)
        val names = Coaches.all.map { it.name }
        assertEquals(
            listOf("Mira Calder", "Otto Brindle", "Sable Quinn", "Nia Voss", "Bram Ellison", "Lumen Hart", "King James", "Gotham"),
            names,
        )
        assertTrue(names.none { it.contains("Levy", ignoreCase = true) || it.contains("Gojo", ignoreCase = true) })
        assertEquals("Gotham", Coaches.byId("gotham").name)
        assertTrue(com.seamus.chess.engine.Bots.named.any { it.id == "gotham" && it.name == "Gotham" })
        assertTrue(com.seamus.chess.engine.Bots.named.any { it.id == "james" && it.name == "King James" })
        assertEquals("King James", Coaches.byId("james").name)
        assertEquals("King James", Coaches.byId("seamus").name)
        assertTrue(Coaches.all.all { it.focus.isNotBlank() })
        assertTrue(com.seamus.chess.engine.Bots.named.all { it.focus.isNotBlank() })
        val looks = Coaches.all.map { Coaches.lookFor(it.id) }
        assertEquals(Coaches.all.map { it.id }, looks.map { it.coachId })
        assertEquals(looks.size, looks.map { it.boardId }.toSet().size)
        assertEquals(looks.size, looks.map { it.pieceId }.toSet().size)
        assertEquals(looks.size, looks.map { it.boardName }.toSet().size)
        assertEquals(looks.size, looks.map { it.effectName }.toSet().size)
        assertEquals("Hearth fire", Coaches.lookFor("nia").effectName)
        assertEquals("Black flames", Coaches.lookFor("gotham").effectName)
        val banned = listOf("Domain Expansion", "Jujutsu", "Gojo", "Levy", "Infinite Void")
        looks.forEach { look ->
            val text = "${look.boardName} ${look.pieceName} ${look.effectName}"
            assertTrue(banned.none { text.contains(it, ignoreCase = true) })
        }
        assertEquals("Crown Ink", Coaches.lookFor("james").boardName)
        assertEquals("Crown Ink", Coaches.lookFor("seamus").boardName)
    }

    @Test
    fun callCoachSuggestsALegalMove() {
        val board = Board.start()
        val hint = Coaches.hint(board, Coaches.byId("mira"))
        assertNotNull(hint)
        val legal = board.generateLegalMoves().any { it.from == hint!!.from && it.to == hint.to }
        assertTrue(legal)
        assertTrue(hint!!.text.contains(hint.san))
    }

    @Test
    fun liveReviewGradesThePlayedMove() {
        val board = Board.start()
        val move = board.moveFromUci("e2e4")
        assertNotNull(move)
        val review = Coaches.liveReview(board, move!!, Coaches.byId("otto"))
        assertEquals("e4", review.playedSan)
        assertFalse(review.grade.isBlank())
        assertTrue(review.text.contains(review.playedSan))
    }

    @Test
    fun lumenHartCanHintAndReview() {
        val board = Board.start()
        val coach = Coaches.byId("lumen")
        assertEquals("Lumen Hart", coach.name)
        val hint = Coaches.hint(board, coach)
        assertNotNull(hint)
        assertTrue(board.generateLegalMoves().any { it.from == hint!!.from && it.to == hint.to })
        val move = board.moveFromUci("d2d4")
        assertNotNull(move)
        val review = Coaches.liveReview(board, move!!, coach)
        assertEquals("d4", review.playedSan)
        assertTrue(review.text.contains("d4"))
    }

    @Test
    fun jamesCoachCanHintAndReview() {
        val board = Board.start()
        val coach = Coaches.byId("james")
        assertEquals("King James", coach.name)
        val hint = Coaches.hint(board, coach)
        assertNotNull(hint)
        assertTrue(board.generateLegalMoves().any { it.from == hint!!.from && it.to == hint.to })
        assertTrue(hint!!.text.contains("clear plan"))
        val move = board.moveFromUci("e2e4")
        assertNotNull(move)
        val review = Coaches.liveReview(board, move!!, coach)
        assertEquals("e4", review.playedSan)
        assertTrue(review.text.contains("e4"))
    }

    @Test
    fun gothamCoachCanHintAndReview() {
        val board = Board.start()
        val coach = Coaches.byId("gotham")
        assertEquals("Gotham", coach.name)
        val hint = Coaches.hint(board, coach)
        assertNotNull(hint)
        assertTrue(board.generateLegalMoves().any { it.from == hint!!.from && it.to == hint.to })
        assertTrue(hint!!.text.contains("Attack"))
        val move = board.moveFromUci("e2e4")
        assertNotNull(move)
        val review = Coaches.liveReview(board, move!!, coach)
        assertEquals("e4", review.playedSan)
        assertTrue(review.text.contains("e4"))
    }
}
