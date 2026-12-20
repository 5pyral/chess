package com.seamus.chess.ui

import androidx.compose.ui.graphics.Color
import com.seamus.chess.data.HolidayCalendar
import com.seamus.chess.data.HolidayIcon
import java.time.LocalDate

data class SeasonLook(
    val holiday: HolidayIcon,
    val title: String,
    val greeting: String,
    val background: Color,
    val panel: Color,
    val text: Color,
    val accent: Color,
)

object HolidayUi {
    fun current(date: LocalDate = LocalDate.now()): SeasonLook = lookFor(HolidayCalendar.iconFor(date))

    fun lookFor(holiday: HolidayIcon): SeasonLook = when (holiday) {
        HolidayIcon.CHRISTMAS -> SeasonLook(
            holiday,
            "Christmas Chess",
            "December table: evergreen, candlelight, and a quiet board.",
            Color(0xFF0E2A1C),
            Color(0xFF163826),
            Color(0xFFF7E7C1),
            Color(0xFFC23B3B),
        )
        HolidayIcon.NEW_YEAR -> SeasonLook(
            holiday,
            "New Year Chess",
            "A fresh year, a clean board.",
            Color(0xFF10182C),
            Color(0xFF1B2744),
            Color(0xFFF4E7A8),
            Color(0xFF8FD3FF),
        )
        HolidayIcon.VALENTINE -> SeasonLook(
            holiday,
            "Valentine Chess",
            "Play a thoughtful game today.",
            Color(0xFF3A1220),
            Color(0xFF5A1830),
            Color(0xFFFFE4EC),
            Color(0xFFFF8AAB),
        )
        HolidayIcon.PATRICK -> SeasonLook(
            holiday,
            "St. Patrick Chess",
            "Green felt and a sharp eye.",
            Color(0xFF0E2A18),
            Color(0xFF145A32),
            Color(0xFFE5F6D8),
            Color(0xFFB6E388),
        )
        HolidayIcon.HALLOWEEN -> SeasonLook(
            holiday,
            "Halloween Chess",
            "October board: long shadows and bold moves.",
            Color(0xFF1A0E08),
            Color(0xFF2A1408),
            Color(0xFFFFE2B8),
            Color(0xFFF08A24),
        )
        HolidayIcon.THANKSGIVING -> SeasonLook(
            holiday,
            "Thanksgiving Chess",
            "A warm table and a careful plan.",
            Color(0xFF2A180C),
            Color(0xFF6A3A12),
            Color(0xFFF8E6C4),
            Color(0xFFF0C36A),
        )
        HolidayIcon.DEFAULT -> SeasonLook(
            holiday,
            "Chess",
            "Pick a bot, a coach, or a friend.",
            Color(0xFF14110E),
            Color(0xFF221C16),
            Color(0xFFF3E6C4),
            Color(0xFFD8C15A),
        )
    }
}
