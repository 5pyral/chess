package com.seamus.chess.engine

class Board private constructor(
    val squares: IntArray,
    var side: Int,
    var castle: Int,
    var epSquare: Int,
    var halfmove: Int,
    var fullmove: Int,
) {
    fun copy(): Board = Board(squares.copyOf(), side, castle, epSquare, halfmove, fullmove)

    fun fen(): String {
        val sb = StringBuilder()
        for (rank in 7 downTo 0) {
            var empty = 0
            for (file in 0..7) {
                val piece = squares[squareOf(file, rank)]
                if (piece == 0) {
                    empty++
                } else {
                    if (empty > 0) {
                        sb.append(empty)
                        empty = 0
                    }
                    sb.append(
                        when (piece) {
                            PAWN -> 'P'
                            KNIGHT -> 'N'
                            BISHOP -> 'B'
                            ROOK -> 'R'
                            QUEEN -> 'Q'
                            KING -> 'K'
                            -PAWN -> 'p'
                            -KNIGHT -> 'n'
                            -BISHOP -> 'b'
                            -ROOK -> 'r'
                            -QUEEN -> 'q'
                            -KING -> 'k'
                            else -> '?'
                        },
                    )
                }
            }
            if (empty > 0) sb.append(empty)
            if (rank > 0) sb.append('/')
        }
        sb.append(if (side == WHITE) " w " else " b ")
        if (castle == 0) {
            sb.append('-')
        } else {
            if (castle and CASTLE_WK != 0) sb.append('K')
            if (castle and CASTLE_WQ != 0) sb.append('Q')
            if (castle and CASTLE_BK != 0) sb.append('k')
            if (castle and CASTLE_BQ != 0) sb.append('q')
        }
        sb.append(' ')
        sb.append(if (epSquare >= 0) squareName(epSquare) else "-")
        sb.append(' ').append(halfmove).append(' ').append(fullmove)
        return sb.toString()
    }

    fun positionKey(): String = fen().substringBeforeLast(' ').substringBeforeLast(' ')

    fun kingSquare(who: Int): Int {
        val target = KING * who
        for (sq in 0..63) if (squares[sq] == target) return sq
        return -1
    }

    fun inCheck(who: Int = side): Boolean {
        val king = kingSquare(who)
        return king >= 0 && isSquareAttacked(king, -who)
    }

    fun isSquareAttacked(square: Int, bySide: Int): Boolean {
        val file = fileOf(square)
        val rank = rankOf(square)
        val pawnRank = rank - bySide
        if (pawnRank in 0..7) {
            if (file > 0 && squares[squareOf(file - 1, pawnRank)] == PAWN * bySide) return true
            if (file < 7 && squares[squareOf(file + 1, pawnRank)] == PAWN * bySide) return true
        }
        for ((df, dr) in KNIGHT_DELTAS) {
            val f = file + df
            val r = rank + dr
            if (onBoard(f, r) && squares[squareOf(f, r)] == KNIGHT * bySide) return true
        }
        for ((df, dr) in KING_DELTAS) {
            val f = file + df
            val r = rank + dr
            if (onBoard(f, r) && squares[squareOf(f, r)] == KING * bySide) return true
        }
        if (slidesAttack(square, bySide, BISHOP_DELTAS, BISHOP, QUEEN)) return true
        if (slidesAttack(square, bySide, ROOK_DELTAS, ROOK, QUEEN)) return true
        return false
    }

    private fun slidesAttack(
        square: Int,
        bySide: Int,
        deltas: Array<IntArray>,
        minor: Int,
        queen: Int,
    ): Boolean {
        val startFile = fileOf(square)
        val startRank = rankOf(square)
        for (delta in deltas) {
            var file = startFile + delta[0]
            var rank = startRank + delta[1]
            while (onBoard(file, rank)) {
                val piece = squares[squareOf(file, rank)]
                if (piece != 0) {
                    val type = pieceType(piece)
                    if (pieceSide(piece) == bySide && (type == minor || type == queen)) return true
                    break
                }
                file += delta[0]
                rank += delta[1]
            }
        }
        return false
    }

    fun generateLegalMoves(): List<Move> {
        val mover = side
        return generatePseudoMoves().filter { move ->
            val next = copy()
            next.apply(move)
            !next.inCheck(mover)
        }
    }

    fun generatePseudoMoves(): List<Move> {
        val moves = ArrayList<Move>(64)
        for (from in 0..63) {
            val piece = squares[from]
            if (piece == 0 || pieceSide(piece) != side) continue
            when (pieceType(piece)) {
                PAWN -> pawnMoves(from, moves)
                KNIGHT -> leapMoves(from, KNIGHT_DELTAS, moves)
                BISHOP -> slideMoves(from, BISHOP_DELTAS, moves)
                ROOK -> slideMoves(from, ROOK_DELTAS, moves)
                QUEEN -> {
                    slideMoves(from, BISHOP_DELTAS, moves)
                    slideMoves(from, ROOK_DELTAS, moves)
                }
                KING -> {
                    leapMoves(from, KING_DELTAS, moves)
                    castleMoves(from, moves)
                }
            }
        }
        return moves
    }

    private fun pawnMoves(from: Int, moves: MutableList<Move>) {
        val file = fileOf(from)
        val rank = rankOf(from)
        val dir = side
        val startRank = if (side == WHITE) 1 else 6
        val promoRank = if (side == WHITE) 7 else 0
        val oneRank = rank + dir
        if (oneRank in 0..7) {
            val one = squareOf(file, oneRank)
            if (squares[one] == 0) {
                addPawnMove(from, one, 0, false, oneRank == promoRank, moves)
                val twoRank = rank + 2 * dir
                if (rank == startRank && twoRank in 0..7) {
                    val two = squareOf(file, twoRank)
                    if (squares[two] == 0) {
                        moves.add(Move(from, two, doublePawn = true))
                    }
                }
            }
            for (df in intArrayOf(-1, 1)) {
                val capFile = file + df
                if (!onBoard(capFile, oneRank)) continue
                val to = squareOf(capFile, oneRank)
                val target = squares[to]
                if (target != 0 && pieceSide(target) == -side) {
                    addPawnMove(from, to, target, false, oneRank == promoRank, moves)
                } else if (to == epSquare) {
                    val capturedSq = squareOf(capFile, rank)
                    val captured = squares[capturedSq]
                    if (captured == PAWN * -side) {
                        moves.add(Move(from, to, captured = captured, enPassant = true))
                    }
                }
            }
        }
    }

    private fun addPawnMove(
        from: Int,
        to: Int,
        captured: Int,
        enPassant: Boolean,
        promotion: Boolean,
        moves: MutableList<Move>,
    ) {
        if (promotion) {
            for (promo in intArrayOf(QUEEN, ROOK, BISHOP, KNIGHT)) {
                moves.add(Move(from, to, promotion = promo, captured = captured, enPassant = enPassant))
            }
        } else {
            moves.add(Move(from, to, captured = captured, enPassant = enPassant))
        }
    }

    private fun leapMoves(from: Int, deltas: Array<IntArray>, moves: MutableList<Move>) {
        val file = fileOf(from)
        val rank = rankOf(from)
        for (delta in deltas) {
            val f = file + delta[0]
            val r = rank + delta[1]
            if (!onBoard(f, r)) continue
            val to = squareOf(f, r)
            val target = squares[to]
            if (target == 0 || pieceSide(target) != side) {
                moves.add(Move(from, to, captured = target))
            }
        }
    }

    private fun slideMoves(from: Int, deltas: Array<IntArray>, moves: MutableList<Move>) {
        val startFile = fileOf(from)
        val startRank = rankOf(from)
        for (delta in deltas) {
            var file = startFile + delta[0]
            var rank = startRank + delta[1]
            while (onBoard(file, rank)) {
                val to = squareOf(file, rank)
                val target = squares[to]
                if (target == 0) {
                    moves.add(Move(from, to))
                } else {
                    if (pieceSide(target) != side) moves.add(Move(from, to, captured = target))
                    break
                }
                file += delta[0]
                rank += delta[1]
            }
        }
    }

    private fun castleMoves(from: Int, moves: MutableList<Move>) {
        if (inCheck(side)) return
        if (side == WHITE && from == 4) {
            if (castle and CASTLE_WK != 0 &&
                squares[5] == 0 && squares[6] == 0 &&
                squares[7] == ROOK &&
                !isSquareAttacked(5, BLACK) && !isSquareAttacked(6, BLACK)
            ) {
                moves.add(Move(4, 6, castle = true))
            }
            if (castle and CASTLE_WQ != 0 &&
                squares[1] == 0 && squares[2] == 0 && squares[3] == 0 &&
                squares[0] == ROOK &&
                !isSquareAttacked(3, BLACK) && !isSquareAttacked(2, BLACK)
            ) {
                moves.add(Move(4, 2, castle = true))
            }
        } else if (side == BLACK && from == 60) {
            if (castle and CASTLE_BK != 0 &&
                squares[61] == 0 && squares[62] == 0 &&
                squares[63] == -ROOK &&
                !isSquareAttacked(61, WHITE) && !isSquareAttacked(62, WHITE)
            ) {
                moves.add(Move(60, 62, castle = true))
            }
            if (castle and CASTLE_BQ != 0 &&
                squares[57] == 0 && squares[58] == 0 && squares[59] == 0 &&
                squares[56] == -ROOK &&
                !isSquareAttacked(59, WHITE) && !isSquareAttacked(58, WHITE)
            ) {
                moves.add(Move(60, 58, castle = true))
            }
        }
    }

    fun apply(move: Move) {
        val piece = squares[move.from]
        val mover = side
        squares[move.from] = 0
        if (move.enPassant) {
            val capRank = rankOf(move.from)
            squares[squareOf(fileOf(move.to), capRank)] = 0
        }
        squares[move.to] = if (move.promotion != 0) move.promotion * mover else piece
        if (move.castle) {
            when (move.to) {
                6 -> {
                    squares[7] = 0
                    squares[5] = ROOK
                }
                2 -> {
                    squares[0] = 0
                    squares[3] = ROOK
                }
                62 -> {
                    squares[63] = 0
                    squares[61] = -ROOK
                }
                58 -> {
                    squares[56] = 0
                    squares[59] = -ROOK
                }
            }
        }
        if (pieceType(piece) == KING) {
            castle = if (mover == WHITE) castle and (CASTLE_BK or CASTLE_BQ) else castle and (CASTLE_WK or CASTLE_WQ)
        }
        clearCastleForSquare(move.from)
        clearCastleForSquare(move.to)
        epSquare = if (move.doublePawn) squareOf(fileOf(move.from), (rankOf(move.from) + rankOf(move.to)) / 2) else -1
        halfmove = if (pieceType(piece) == PAWN || move.captured != 0) 0 else halfmove + 1
        if (mover == BLACK) fullmove++
        side = -side
    }

    private fun clearCastleForSquare(square: Int) {
        when (square) {
            0 -> castle = castle and CASTLE_WQ.inv()
            7 -> castle = castle and CASTLE_WK.inv()
            56 -> castle = castle and CASTLE_BQ.inv()
            63 -> castle = castle and CASTLE_BK.inv()
        }
    }

    fun findMove(from: Int, to: Int, promotion: Int = 0): Move? {
        val legal = generateLegalMoves().filter { it.from == from && it.to == to }
        if (legal.isEmpty()) return null
        if (promotion != 0) return legal.firstOrNull { it.promotion == promotion }
        return legal.firstOrNull { it.promotion == QUEEN } ?: legal.first()
    }

    fun result(historyKeys: List<String> = emptyList()): GameResult {
        val legal = generateLegalMoves()
        if (legal.isEmpty()) {
            return if (inCheck()) {
                if (side == WHITE) GameResult.BLACK_WIN else GameResult.WHITE_WIN
            } else {
                GameResult.STALEMATE
            }
        }
        if (halfmove >= 100) return GameResult.FIFTY_MOVE
        if (insufficientMaterial()) return GameResult.INSUFFICIENT
        if (historyKeys.isNotEmpty()) {
            val key = positionKey()
            if (historyKeys.count { it == key } >= 3) return GameResult.THREEFOLD
        }
        return GameResult.ONGOING
    }

    fun insufficientMaterial(): Boolean {
        val pieces = squares.filter { it != 0 && pieceType(it) != KING }
        if (pieces.isEmpty()) return true
        if (pieces.size == 1 && pieceType(pieces[0]) in intArrayOf(KNIGHT, BISHOP)) return true
        if (pieces.size == 2 && pieces.all { pieceType(it) == BISHOP } && pieceSide(pieces[0]) != pieceSide(pieces[1])) {
            val bishops = squares.indices.filter { pieceType(squares[it]) == BISHOP }
            if (bishops.size == 2) {
                val c1 = (fileOf(bishops[0]) + rankOf(bishops[0])) and 1
                val c2 = (fileOf(bishops[1]) + rankOf(bishops[1])) and 1
                return c1 == c2
            }
        }
        return false
    }

    companion object {
        private val KNIGHT_DELTAS = arrayOf(
            intArrayOf(1, 2), intArrayOf(1, -2), intArrayOf(-1, 2), intArrayOf(-1, -2),
            intArrayOf(2, 1), intArrayOf(2, -1), intArrayOf(-2, 1), intArrayOf(-2, -1),
        )
        private val KING_DELTAS = arrayOf(
            intArrayOf(1, 0), intArrayOf(-1, 0), intArrayOf(0, 1), intArrayOf(0, -1),
            intArrayOf(1, 1), intArrayOf(1, -1), intArrayOf(-1, 1), intArrayOf(-1, -1),
        )
        private val BISHOP_DELTAS = arrayOf(
            intArrayOf(1, 1), intArrayOf(1, -1), intArrayOf(-1, 1), intArrayOf(-1, -1),
        )
        private val ROOK_DELTAS = arrayOf(
            intArrayOf(1, 0), intArrayOf(-1, 0), intArrayOf(0, 1), intArrayOf(0, -1),
        )

        fun start(): Board = fromFen("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1")

        fun fromFen(fen: String): Board {
            val parts = fen.trim().split(Regex("\\s+"))
            require(parts.size >= 4) { "Bad FEN $fen" }
            val squares = IntArray(64)
            var rank = 7
            var file = 0
            for (ch in parts[0]) {
                when {
                    ch == '/' -> {
                        rank--
                        file = 0
                    }
                    ch.isDigit() -> file += ch - '0'
                    else -> {
                        val piece = when (ch) {
                            'P' -> PAWN
                            'N' -> KNIGHT
                            'B' -> BISHOP
                            'R' -> ROOK
                            'Q' -> QUEEN
                            'K' -> KING
                            'p' -> -PAWN
                            'n' -> -KNIGHT
                            'b' -> -BISHOP
                            'r' -> -ROOK
                            'q' -> -QUEEN
                            'k' -> -KING
                            else -> error("Bad FEN piece $ch")
                        }
                        squares[squareOf(file, rank)] = piece
                        file++
                    }
                }
            }
            val side = if (parts[1] == "w") WHITE else BLACK
            var castle = 0
            if (parts[2] != "-") {
                if ('K' in parts[2]) castle = castle or CASTLE_WK
                if ('Q' in parts[2]) castle = castle or CASTLE_WQ
                if ('k' in parts[2]) castle = castle or CASTLE_BK
                if ('q' in parts[2]) castle = castle or CASTLE_BQ
            }
            val ep = if (parts[3] == "-") -1 else parseSquare(parts[3])
            val half = parts.getOrNull(4)?.toIntOrNull() ?: 0
            val full = parts.getOrNull(5)?.toIntOrNull() ?: 1
            return Board(squares, side, castle, ep, half, full)
        }
    }
}
