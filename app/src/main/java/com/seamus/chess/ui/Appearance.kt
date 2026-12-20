package com.seamus.chess.ui

import androidx.compose.ui.graphics.Color

data class BoardTheme(
    val id: String,
    val name: String,
    val light: Color,
    val dark: Color,
    val selected: Color,
    val lastMove: Color,
    val check: Color,
    val border: Color,
    val moveDot: Color,
)

data class PieceStyle(
    val id: String,
    val name: String,
    val blurb: String,
)

object Appearance {
    val boards = listOf(
        BoardTheme("classic", "Classic felt", Color(0xFFE8D3A2), Color(0xFF6E8B4A), Color(0xFFD8C15A), Color(0xFFC9A227), Color(0xFFC4503A), Color(0x66F3E6C4), Color(0xCC1B3A2A)),
        BoardTheme("walnut", "Walnut", Color(0xFFE7C9A0), Color(0xFF8B5A2B), Color(0xFFE0B15A), Color(0xFFC9842A), Color(0xFFB33A2B), Color(0x66F3E6C4), Color(0xCC3A2414)),
        BoardTheme("ice", "Ice", Color(0xFFE8F4FA), Color(0xFF6FA4C4), Color(0xFF9AD0EA), Color(0xFF4F8FB3), Color(0xFFD45B6A), Color(0x88D7EEF8), Color(0xCC1C3D52)),
        BoardTheme("midnight", "Midnight", Color(0xFF3A4158), Color(0xFF1B2030), Color(0xFF7C8CFF), Color(0xFF5966C9), Color(0xFFE07070), Color(0x668A93B5), Color(0xCCE8ECFF)),
        BoardTheme(
            id = "night-technique",
            name = "Night Technique",
            light = Color(0xFF2A2438),
            dark = Color(0xFF14101C),
            selected = Color(0xFF7C5CFF),
            lastMove = Color(0xFF3DDCFF),
            check = Color(0xFFE23B6A),
            border = Color(0x887C5CFF),
            moveDot = Color(0xCC3DDCFF),
        ),
    )

    val pieces = listOf(
        PieceStyle("classic", "Classic 2D", "The original flat glyph set."),
        PieceStyle("sculpted", "Sculpted 3D", "Shaded pieces with a raised look."),
        PieceStyle("invisible", "Invisible", "Pieces are hidden. Squares, last move, and legal dots stay visible."),
        PieceStyle("letters", "Letters", "High-contrast letter pieces."),
        PieceStyle("neon", "Neon outline", "Glowing outlines on a dark board."),
        PieceStyle(
            id = "night-seals",
            name = "Night seals",
            blurb = "Original talisman pieces inspired by a dark sorcery mood. No characters or logos.",
        ),
    )

    fun board(id: String) = boards.firstOrNull { it.id == id } ?: boards.first()
    fun piece(id: String) = pieces.firstOrNull { it.id == id } ?: pieces.first()
}
