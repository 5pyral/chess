package com.seamus.chess.engine

const val WHITE = 1
const val BLACK = -1

const val PAWN = 1
const val KNIGHT = 2
const val BISHOP = 3
const val ROOK = 4
const val QUEEN = 5
const val KING = 6

const val CASTLE_WK = 1
const val CASTLE_WQ = 2
const val CASTLE_BK = 4
const val CASTLE_BQ = 8

fun pieceType(piece: Int): Int = kotlin.math.abs(piece)

fun pieceSide(piece: Int): Int = when {
    piece > 0 -> WHITE
    piece < 0 -> BLACK
    else -> 0
}

fun fileOf(square: Int): Int = square and 7

fun rankOf(square: Int): Int = square shr 3

fun squareOf(file: Int, rank: Int): Int = rank * 8 + file

fun onBoard(file: Int, rank: Int): Boolean = file in 0..7 && rank in 0..7

fun squareName(square: Int): String = "${'a' + fileOf(square)}${rankOf(square) + 1}"

fun parseSquare(name: String): Int {
    require(name.length == 2) { "Bad square $name" }
    val file = name[0] - 'a'
    val rank = name[1] - '1'
    require(onBoard(file, rank)) { "Bad square $name" }
    return squareOf(file, rank)
}

fun pieceGlyph(piece: Int): String = when (piece) {
    PAWN -> "♙"
    KNIGHT -> "♘"
    BISHOP -> "♗"
    ROOK -> "♖"
    QUEEN -> "♕"
    KING -> "♔"
    -PAWN -> "♟"
    -KNIGHT -> "♞"
    -BISHOP -> "♝"
    -ROOK -> "♜"
    -QUEEN -> "♛"
    -KING -> "♚"
    else -> ""
}

fun pieceLetter(type: Int): String = when (type) {
    KNIGHT -> "N"
    BISHOP -> "B"
    ROOK -> "R"
    QUEEN -> "Q"
    KING -> "K"
    else -> ""
}

data class Move(
    val from: Int,
    val to: Int,
    val promotion: Int = 0,
    val captured: Int = 0,
    val enPassant: Boolean = false,
    val castle: Boolean = false,
    val doublePawn: Boolean = false,
) {
    fun uci(): String {
        val promo = when (promotion) {
            QUEEN -> "q"
            ROOK -> "r"
            BISHOP -> "b"
            KNIGHT -> "n"
            else -> ""
        }
        return squareName(from) + squareName(to) + promo
    }
}

enum class GameResult {
    ONGOING,
    WHITE_WIN,
    BLACK_WIN,
    STALEMATE,
    FIFTY_MOVE,
    THREEFOLD,
    INSUFFICIENT,
}

fun GameResult.isOver(): Boolean = this != GameResult.ONGOING

fun GameResult.winner(): Int = when (this) {
    GameResult.WHITE_WIN -> WHITE
    GameResult.BLACK_WIN -> BLACK
    else -> 0
}
