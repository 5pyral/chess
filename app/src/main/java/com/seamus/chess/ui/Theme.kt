package com.seamus.chess.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.seamus.chess.data.HolidayIcon

val Felt = Color(0xFF1B3A2A)
val Ink = Color(0xFF14110E)
val Panel = Color(0xFF221C16)
val Cream = Color(0xFFF3E6C4)
val LightSquare = Color(0xFFE8D3A2)
val DarkSquare = Color(0xFF6E8B4A)
val SelectSquare = Color(0xFFD8C15A)
val LastMoveSquare = Color(0xFFC9A227)
val CheckSquare = Color(0xFFC4503A)
val MoveDot = Color(0xCC1B3A2A)

@Composable
fun ChessTheme(season: SeasonLook = HolidayUi.lookFor(HolidayIcon.DEFAULT), content: @Composable () -> Unit) {
    val themed = darkColorScheme(
        primary = season.accent,
        onPrimary = Color(0xFF1A160F),
        background = season.background,
        onBackground = season.text,
        surface = season.panel,
        onSurface = season.text,
        secondary = season.accent,
        onSecondary = Color(0xFF1A160F),
    )
    MaterialTheme(colorScheme = themed, content = content)
}
