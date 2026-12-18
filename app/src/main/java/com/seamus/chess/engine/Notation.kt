package com.seamus.chess.engine

object Notation {
    fun san(board: Board, move: Move): String {
        if (move.castle) {
            val body = if (fileOf(move.to) == 6) "O-O" else "O-O-O"
            return body + suffix(board, move)
        }
        val piece = board.squares[move.from]
        val type = pieceType(piece)
        val capture = move.captured != 0 || move.enPassant
        val sb = StringBuilder()
        if (type == PAWN) {
            if (capture) sb.append('a' + fileOf(move.from)).append('x')
            sb.append(squareName(move.to))
            if (move.promotion != 0) sb.append('=').append(pieceLetter(move.promotion))
        } else {
            sb.append(pieceLetter(type))
            sb.append(disambiguation(board, move, type))
            if (capture) sb.append('x')
            sb.append(squareName(move.to))
        }
        sb.append(suffix(board, move))
        return sb.toString()
    }

    private fun disambiguation(board: Board, move: Move, type: Int): String {
        val rivals = board.generateLegalMoves().filter {
            it.to == move.to && it.from != move.from && pieceType(board.squares[it.from]) == type
        }
        if (rivals.isEmpty()) return ""
        val sameFile = rivals.any { fileOf(it.from) == fileOf(move.from) }
        val sameRank = rivals.any { rankOf(it.from) == rankOf(move.from) }
        return when {
            !sameFile -> "${'a' + fileOf(move.from)}"
            !sameRank -> "${rankOf(move.from) + 1}"
            else -> squareName(move.from)
        }
    }

    private fun suffix(board: Board, move: Move): String {
        val next = board.copy()
        next.apply(move)
        if (!next.inCheck()) return ""
        return if (next.generateLegalMoves().isEmpty()) "#" else "+"
    }

    fun pvSan(start: Board, moves: List<Move>, limit: Int = 6): List<String> {
        val board = start.copy()
        val out = ArrayList<String>()
        for (move in moves.take(limit)) {
            val legal = board.generateLegalMoves().firstOrNull {
                it.from == move.from && it.to == move.to && it.promotion == move.promotion
            } ?: break
            out.add(san(board, legal))
            board.apply(legal)
        }
        return out
    }
}
