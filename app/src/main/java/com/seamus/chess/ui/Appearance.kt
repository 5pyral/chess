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
    val pattern: String = "plain",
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
        BoardTheme("mira-light", "First Light", Color(0xFFFFF1C9), Color(0xFF7EAA78), Color(0xFFF0C14A), Color(0xFFE7B13A), Color(0xFFD4654A), Color(0x88FFF6D8), Color(0xCC3E5A3A), "sunrise"),
        BoardTheme("otto-cross", "Crossfire", Color(0xFFF3D7A8), Color(0xFF5A4636), Color(0xFFFF8A4A), Color(0xFFE07030), Color(0xFFC43C32), Color(0x88FFE0B0), Color(0xCC2A1C14), "slash"),
        BoardTheme("sable-quiet", "Long Quiet", Color(0xFFD5DDED), Color(0xFF3A4664), Color(0xFFB7C8F0), Color(0xFF8EA4D8), Color(0xFFD07088), Color(0x88E7EEF8), Color(0xCCE7EEF8), "rings"),
        BoardTheme("nia-current", "Red Current", Color(0xFFF6D2C8), Color(0xFF8A3038), Color(0xFFFF6A72), Color(0xFFE04850), Color(0xFFFFD0A8), Color(0x88FFD8D0), Color(0xCC4A1820), "current"),
        BoardTheme("bram-keep", "Stonekeep", Color(0xFFE4E0D2), Color(0xFF5C6A58), Color(0xFFC5D2B0), Color(0xFF8AA07A), Color(0xFFC45A48), Color(0x88F4F0E4), Color(0xCC2C3830), "stone"),
        BoardTheme("lumen-prism", "Prism Court", Color(0xFFD8F4F2), Color(0xFF3A4E78), Color(0xFF7AF0E0), Color(0xFF5AD0C8), Color(0xFFE070C8), Color(0x88E7FBFF), Color(0xCCE7FBFF), "facet"),
        BoardTheme("james-ink", "Crown Ink", Color(0xFFF3E2B0), Color(0xFF2A2418), Color(0xFFE2B84A), Color(0xFFC9A24A), Color(0xFFD06048), Color(0x88FFE7A8), Color(0xCCF3E2B0), "ink"),
        BoardTheme("gotham-lantern", "Rook Lantern", Color(0xFFE8C8A0), Color(0xFF3A2A22), Color(0xFFE08A48), Color(0xFFC46A30), Color(0xFFE05040), Color(0x88F0D2B0), Color(0xCCF0D2B0), "lantern"),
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
        PieceStyle("mira-dawn", "Dawn pieces", "Full sunrise pieces: petals, rays, and a sun crown."),
        PieceStyle("otto-spark", "Spark pieces", "Full shard pieces with sharp points and jagged towers."),
        PieceStyle("sable-crescent", "Crescent pieces", "Full crescent pieces with curved heads and moon crowns."),
        PieceStyle("nia-rush", "Rush pieces", "Full forward-leaning pieces built like arrows and spears."),
        PieceStyle("bram-shield", "Shield pieces", "Full shield pieces and a squat keep rook."),
        PieceStyle("lumen-facet", "Facet pieces", "Full gem-cut pieces with crystal heads and prism towers."),
        PieceStyle("james-crown", "Ink crown pieces", "Full ink court pieces with gold rims and court crowns."),
        PieceStyle("gotham-marks", "Lantern pieces", "Full lantern pieces with lamp bodies and window lines."),
    )

    val coachPieceIds = setOf(
        "mira-dawn", "otto-spark", "sable-crescent", "nia-rush",
        "bram-shield", "lumen-facet", "james-crown", "gotham-marks",
    )

    fun board(id: String) = boards.firstOrNull { it.id == id } ?: boards.first()
    fun piece(id: String) = pieces.firstOrNull { it.id == id } ?: pieces.first()
}
