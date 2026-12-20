package com.seamus.chess

import com.seamus.chess.data.AccountStore
import com.seamus.chess.data.HolidayCalendar
import com.seamus.chess.data.HolidayIcon
import com.seamus.chess.engine.Game
import com.seamus.chess.engine.moveFromUci
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ChessUpdateTest {
    @Test
    fun decemberUsesChristmasIcon() {
        assertEquals(HolidayIcon.CHRISTMAS, HolidayCalendar.iconFor(LocalDate.of(2026, 12, 1)))
        assertEquals(HolidayIcon.CHRISTMAS, HolidayCalendar.iconFor(LocalDate.of(2026, 12, 25)))
    }

    @Test
    fun otherHolidaysSwitchByDate() {
        assertEquals(HolidayIcon.NEW_YEAR, HolidayCalendar.iconFor(LocalDate.of(2026, 1, 1)))
        assertEquals(HolidayIcon.VALENTINE, HolidayCalendar.iconFor(LocalDate.of(2026, 2, 14)))
        assertEquals(HolidayIcon.PATRICK, HolidayCalendar.iconFor(LocalDate.of(2026, 3, 17)))
        assertEquals(HolidayIcon.HALLOWEEN, HolidayCalendar.iconFor(LocalDate.of(2026, 10, 12)))
        assertEquals(HolidayIcon.THANKSGIVING, HolidayCalendar.iconFor(HolidayCalendar.thanksgiving(2026)))
        assertEquals(HolidayIcon.DEFAULT, HolidayCalendar.iconFor(LocalDate.of(2026, 6, 2)))
    }

    @Test
    fun savedMovesReloadToTheSamePosition() {
        val game = Game()
        val first = game.board.moveFromUci("e2e4")
        assertNotNull(first)
        game.play(first!!)
        val second = game.board.moveFromUci("e7e5")
        game.play(second!!)
        val restored = Game()
        restored.load(game.uciMoves())
        assertEquals(game.board.fen(), restored.board.fen())
        assertEquals(listOf("e2e4", "e7e5"), restored.uciMoves())
    }

    @Test
    fun passwordHashIsStableAndSalted() {
        val hash = AccountStore.hash("secret", "abcd")
        assertEquals(hash, AccountStore.hash("secret", "abcd"))
        assertTrue(hash != AccountStore.hash("secret", "ffff"))
        assertEquals(64, hash.length)
    }
}
