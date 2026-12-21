package com.seamus.chess.engine

fun Board.moveFromUci(uci: String): Move? {
    if (uci.length < 4) return null
    val from = runCatching { parseSquare(uci.substring(0, 2)) }.getOrNull() ?: return null
    val to = runCatching { parseSquare(uci.substring(2, 4)) }.getOrNull() ?: return null
    val promotion = when (uci.getOrNull(4)?.lowercaseChar()) {
        'q' -> QUEEN
        'r' -> ROOK
        'b' -> BISHOP
        'n' -> KNIGHT
        else -> 0
    }
    return generateLegalMoves().firstOrNull {
        it.from == from && it.to == to && (promotion == 0 || it.promotion == promotion)
    }
}
