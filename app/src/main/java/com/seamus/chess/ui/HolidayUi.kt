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
    val glow: Color,
    val mist: Color,
)

object HolidayUi {
    fun current(date: LocalDate = LocalDate.now()): SeasonLook = lookFor(HolidayCalendar.iconFor(date))

    fun lookFor(holiday: HolidayIcon): SeasonLook = when (holiday) {
        HolidayIcon.CHRISTMAS -> SeasonLook(
            holiday,
            "Christmas Chess",
            "Evergreen light, candle gold, and a quiet board.",
            Color(0xFF07160F),
            Color(0xFF143024),
            Color(0xFFFFF1D2),
            Color(0xFFE24B4B),
            Color(0xFFD4B15A),
            Color(0xFF1E4A32),
        )
        HolidayIcon.NEW_YEAR -> SeasonLook(
            holiday,
            "New Year Chess",
            "A fresh year, a clean board, and a sharper plan.",
            Color(0xFF070B18),
            Color(0xFF16203A),
            Color(0xFFFFF4C8),
            Color(0xFF7AD7FF),
            Color(0xFFFFD978),
            Color(0xFF24345C),
        )
        HolidayIcon.VALENTINE -> SeasonLook(
            holiday,
            "Valentine Chess",
            "Play a thoughtful game and keep the board warm.",
            Color(0xFF1C0810),
            Color(0xFF4A1628),
            Color(0xFFFFE8F0),
            Color(0xFFFF8AAB),
            Color(0xFFFFC1D4),
            Color(0xFF6A2440),
        )
        HolidayIcon.PATRICK -> SeasonLook(
            holiday,
            "St. Patrick Chess",
            "Green felt, gold edges, and a sharp eye.",
            Color(0xFF07140C),
            Color(0xFF124428),
            Color(0xFFE8F8D8),
            Color(0xFFB6E388),
            Color(0xFFE7C86A),
            Color(0xFF1C5A34),
        )
        HolidayIcon.HALLOWEEN -> SeasonLook(
            holiday,
            "Halloween Chess",
            "Long shadows, ember light, and bold moves.",
            Color(0xFF100804),
            Color(0xFF2A160C),
            Color(0xFFFFE6C4),
            Color(0xFFF08A24),
            Color(0xFFFFC56A),
            Color(0xFF3A1C0C),
        )
        HolidayIcon.THANKSGIVING -> SeasonLook(
            holiday,
            "Thanksgiving Chess",
            "A warm table, gold light, and a careful plan.",
            Color(0xFF160C06),
            Color(0xFF4A2810),
            Color(0xFFFFF0D4),
            Color(0xFFF0C36A),
            Color(0xFFE08A3C),
            Color(0xFF6A3814),
        )
        HolidayIcon.DEFAULT -> SeasonLook(
            holiday,
            "Chess",
            "Pick a bot, a coach, or a friend.",
            Color(0xFF0C0A08),
            Color(0xFF221C16),
            Color(0xFFF6E8C8),
            Color(0xFFE0C56A),
            Color(0xFFC9A24A),
            Color(0xFF2C241C),
        )
    }
}
