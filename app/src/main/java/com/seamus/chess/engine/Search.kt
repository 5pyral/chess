package com.seamus.chess.engine

data class SearchLimits(
    val maxDepth: Int,
    val timeMs: Long,
    val noiseCp: Int = 0,
    val aggression: Int = 0,
)

data class SearchResult(
    val move: Move?,
    val score: Int,
    val depth: Int,
    val pv: List<Move>,
    val nodes: Int,
)

class Search(private val random: kotlin.random.Random = kotlin.random.Random.Default) {
    @Volatile
    private var stop = false
    private var nodes = 0
    private var deadlineNs = 0L
    private var limits = SearchLimits(1, 100)

    fun stopSearch() {
        stop = true
    }

    fun search(board: Board, limits: SearchLimits): SearchResult {
        this.limits = limits
        stop = false
        nodes = 0
        deadlineNs = System.nanoTime() + limits.timeMs * 1_000_000L
        val root = board.copy()
        val legal = order(root, root.generateLegalMoves(), null)
        if (legal.isEmpty()) {
            val score = if (root.inCheck()) -MATE else 0
            return SearchResult(null, score, 0, emptyList(), 0)
        }
        var bestMove = legal.first()
        var bestScore = -INF
        var bestPv = listOf(bestMove)
        var reached = 1
        for (depth in 1..limits.maxDepth) {
            if (timeUp()) break
            var localBest: Move? = null
            var localScore = -INF
            var alpha = -INF
            val pv = ArrayList<Move>()
            for (move in legal) {
                val next = root.copy()
                next.apply(move)
                val childPv = ArrayList<Move>()
                val score = -negamax(next, depth - 1, -INF, -alpha, 1, childPv)
                if (stop && depth > 1) break
                if (score > localScore) {
                    localScore = score
                    localBest = move
                    pv.clear()
                    pv.add(move)
                    pv.addAll(childPv)
                }
                if (score > alpha) alpha = score
            }
            if (localBest != null && !(stop && depth > 1 && localScore == -INF)) {
                bestMove = localBest
                bestScore = localScore
                bestPv = pv
                reached = depth
            }
            if (kotlin.math.abs(bestScore) > MATE - 64) break
        }
        if (limits.noiseCp > 0 && legal.size > 1 && kotlin.math.abs(bestScore) < MATE - 64) {
            bestScore += random.nextInt(-limits.noiseCp, limits.noiseCp + 1)
        }
        return SearchResult(bestMove, bestScore, reached, bestPv, nodes)
    }

    fun scoreMoves(board: Board, limits: SearchLimits): List<Pair<Move, Int>> {
        this.limits = limits
        stop = false
        nodes = 0
        deadlineNs = System.nanoTime() + limits.timeMs * 1_000_000L
        val scored = ArrayList<Pair<Move, Int>>()
        val legal = order(board, board.generateLegalMoves(), null)
        for (move in legal) {
            if (timeUp() && scored.isNotEmpty()) break
            val next = board.copy()
            next.apply(move)
            val score = -negamax(next, (limits.maxDepth - 1).coerceAtLeast(0), -INF, INF, 1, ArrayList())
            scored.add(move to score)
        }
        return scored.sortedByDescending { it.second }
    }

    private fun negamax(
        board: Board,
        depth: Int,
        alphaStart: Int,
        beta: Int,
        ply: Int,
        pv: MutableList<Move>,
    ): Int {
        nodes++
        if ((nodes and 1023) == 0 && timeUp()) {
            stop = true
        }
        if (stop) return evaluate(board)
        if (board.halfmove >= 100 || board.insufficientMaterial()) return 0
        val inCheck = board.inCheck()
        if (depth <= 0) return if (inCheck) quiesce(board, alphaStart, beta, ply, pv) + 8 else quiesce(board, alphaStart, beta, ply, pv)
        val legal = order(board, board.generateLegalMoves(), null)
        if (legal.isEmpty()) return if (inCheck) -MATE + ply else 0
        var alpha = alphaStart
        var best = -INF
        for (move in legal) {
            val next = board.copy()
            next.apply(move)
            val childPv = ArrayList<Move>()
            val score = -negamax(next, depth - 1, -beta, -alpha, ply + 1, childPv)
            if (score > best) best = score
            if (score > alpha) {
                alpha = score
                pv.clear()
                pv.add(move)
                pv.addAll(childPv)
            }
            if (alpha >= beta) break
            if (stop) break
        }
        return best
    }

    private fun quiesce(
        board: Board,
        alphaStart: Int,
        beta: Int,
        ply: Int,
        pv: MutableList<Move>,
    ): Int {
        nodes++
        val stand = evaluate(board)
        if (stand >= beta) return stand
        var alpha = maxOf(alphaStart, stand)
        if (ply > 12) return stand
        val captures = order(
            board,
            board.generateLegalMoves().filter { it.captured != 0 || it.promotion != 0 || board.copy().also { b -> b.apply(it) }.inCheck() },
            null,
        )
        var best = stand
        for (move in captures) {
            val next = board.copy()
            next.apply(move)
            val childPv = ArrayList<Move>()
            val score = -quiesce(next, -beta, -alpha, ply + 1, childPv)
            if (score > best) best = score
            if (score > alpha) {
                alpha = score
                pv.clear()
                pv.add(move)
                pv.addAll(childPv)
            }
            if (alpha >= beta) break
            if (stop) break
        }
        return best
    }

    fun evaluate(board: Board): Int {
        var score = 0
        var whiteBishops = 0
        var blackBishops = 0
        var whiteKing = 4
        var blackKing = 60
        for (sq in 0..63) {
            val piece = board.squares[sq]
            if (piece == 0) continue
            val type = pieceType(piece)
            val side = pieceSide(piece)
            val pstSq = if (side == WHITE) sq else squareOf(fileOf(sq), 7 - rankOf(sq))
            val value = MATERIAL[type] + pst(type, pstSq)
            score += value * side
            if (type == BISHOP) {
                if (side == WHITE) whiteBishops++ else blackBishops++
            }
            if (type == KING) {
                if (side == WHITE) whiteKing = sq else blackKing = sq
            }
        }
        if (whiteBishops >= 2) score += 32
        if (blackBishops >= 2) score -= 32
        score += pawnStructure(board)
        score += kingSafety(board, WHITE, whiteKing)
        score -= kingSafety(board, BLACK, blackKing)
        if (limits.aggression > 0) {
            score += aggressionBonus(board, WHITE) * limits.aggression / 8
            score -= aggressionBonus(board, BLACK) * limits.aggression / 8
        }
        return score * board.side
    }

    private fun pawnStructure(board: Board): Int {
        var score = 0
        val whiteFiles = IntArray(8)
        val blackFiles = IntArray(8)
        for (sq in 0..63) {
            when (board.squares[sq]) {
                PAWN -> whiteFiles[fileOf(sq)]++
                -PAWN -> blackFiles[fileOf(sq)]++
            }
        }
        for (file in 0..7) {
            if (whiteFiles[file] > 1) score -= 12 * (whiteFiles[file] - 1)
            if (blackFiles[file] > 1) score += 12 * (blackFiles[file] - 1)
            val whiteIso = whiteFiles[file] > 0 &&
                (file == 0 || whiteFiles[file - 1] == 0) &&
                (file == 7 || whiteFiles[file + 1] == 0)
            val blackIso = blackFiles[file] > 0 &&
                (file == 0 || blackFiles[file - 1] == 0) &&
                (file == 7 || blackFiles[file + 1] == 0)
            if (whiteIso) score -= 10
            if (blackIso) score += 10
        }
        return score
    }

    private fun kingSafety(board: Board, who: Int, king: Int): Int {
        var shield = 0
        val dir = who
        val rank = rankOf(king)
        val file = fileOf(king)
        for (df in -1..1) {
            val f = file + df
            val r = rank + dir
            if (onBoard(f, r) && board.squares[squareOf(f, r)] == PAWN * who) shield += 8
        }
        if (rankOf(king) != if (who == WHITE) 0 else 7) shield -= 10
        return shield
    }

    private fun aggressionBonus(board: Board, who: Int): Int {
        val enemyKing = board.kingSquare(-who)
        if (enemyKing < 0) return 0
        var bonus = 0
        val kf = fileOf(enemyKing)
        val kr = rankOf(enemyKing)
        for (sq in 0..63) {
            val piece = board.squares[sq]
            if (pieceSide(piece) != who) continue
            val dist = kotlin.math.abs(fileOf(sq) - kf) + kotlin.math.abs(rankOf(sq) - kr)
            val type = pieceType(piece)
            if (type != KING && type != PAWN) bonus += (8 - dist).coerceAtLeast(0) * 3
            if (type == PAWN) {
                val advance = if (who == WHITE) rankOf(sq) else 7 - rankOf(sq)
                if (kotlin.math.abs(fileOf(sq) - kf) <= 1) bonus += advance * 2
            }
        }
        if (board.inCheck(-who)) bonus += 18
        return bonus
    }

    private fun order(board: Board, moves: List<Move>, preferred: Move?): List<Move> {
        return moves.sortedByDescending { move ->
            var score = 0
            if (preferred != null && move.from == preferred.from && move.to == preferred.to) score += 10_000
            if (move.captured != 0) score += 1_000 + MATERIAL[pieceType(move.captured)] - MATERIAL[pieceType(board.squares[move.from])] / 10
            if (move.promotion != 0) score += 800 + MATERIAL[move.promotion]
            if (move.castle) score += 40
            score
        }
    }

    private fun timeUp(): Boolean = System.nanoTime() >= deadlineNs

    companion object {
        const val INF = 1_000_000
        const val MATE = 100_000
        val MATERIAL = intArrayOf(0, 100, 320, 330, 500, 900, 20_000)

        private val PAWN_PST = intArrayOf(
            0, 0, 0, 0, 0, 0, 0, 0,
            5, 10, 10, -20, -20, 10, 10, 5,
            5, -5, -10, 0, 0, -10, -5, 5,
            0, 0, 0, 20, 20, 0, 0, 0,
            5, 5, 10, 25, 25, 10, 5, 5,
            10, 10, 20, 30, 30, 20, 10, 10,
            50, 50, 50, 50, 50, 50, 50, 50,
            0, 0, 0, 0, 0, 0, 0, 0,
        )
        private val KNIGHT_PST = intArrayOf(
            -50, -40, -30, -30, -30, -30, -40, -50,
            -40, -20, 0, 5, 5, 0, -20, -40,
            -30, 5, 10, 15, 15, 10, 5, -30,
            -30, 0, 15, 20, 20, 15, 0, -30,
            -30, 5, 15, 20, 20, 15, 5, -30,
            -30, 0, 10, 15, 15, 10, 0, -30,
            -40, -20, 0, 0, 0, 0, -20, -40,
            -50, -40, -30, -30, -30, -30, -40, -50,
        )
        private val BISHOP_PST = intArrayOf(
            -20, -10, -10, -10, -10, -10, -10, -20,
            -10, 5, 0, 0, 0, 0, 5, -10,
            -10, 10, 10, 10, 10, 10, 10, -10,
            -10, 0, 10, 10, 10, 10, 0, -10,
            -10, 5, 5, 10, 10, 5, 5, -10,
            -10, 0, 5, 10, 10, 5, 0, -10,
            -10, 0, 0, 0, 0, 0, 0, -10,
            -20, -10, -10, -10, -10, -10, -10, -20,
        )
        private val ROOK_PST = intArrayOf(
            0, 0, 0, 5, 5, 0, 0, 0,
            -5, 0, 0, 0, 0, 0, 0, -5,
            -5, 0, 0, 0, 0, 0, 0, -5,
            -5, 0, 0, 0, 0, 0, 0, -5,
            -5, 0, 0, 0, 0, 0, 0, -5,
            -5, 0, 0, 0, 0, 0, 0, -5,
            5, 10, 10, 10, 10, 10, 10, 5,
            0, 0, 0, 0, 0, 0, 0, 0,
        )
        private val QUEEN_PST = intArrayOf(
            -20, -10, -10, -5, -5, -10, -10, -20,
            -10, 0, 5, 0, 0, 0, 0, -10,
            -10, 5, 5, 5, 5, 5, 0, -10,
            0, 0, 5, 5, 5, 5, 0, -5,
            -5, 0, 5, 5, 5, 5, 0, -5,
            -10, 0, 5, 5, 5, 5, 0, -10,
            -10, 0, 0, 0, 0, 0, 0, -10,
            -20, -10, -10, -5, -5, -10, -10, -20,
        )
        private val KING_PST = intArrayOf(
            20, 30, 10, 0, 0, 10, 30, 20,
            20, 20, 0, 0, 0, 0, 20, 20,
            -10, -20, -20, -20, -20, -20, -20, -10,
            -20, -30, -30, -40, -40, -30, -30, -20,
            -30, -40, -40, -50, -50, -40, -40, -30,
            -30, -40, -40, -50, -50, -40, -40, -30,
            -30, -40, -40, -50, -50, -40, -40, -30,
            -30, -40, -40, -50, -50, -40, -40, -30,
        )

        private fun pst(type: Int, sq: Int): Int = when (type) {
            PAWN -> PAWN_PST[sq]
            KNIGHT -> KNIGHT_PST[sq]
            BISHOP -> BISHOP_PST[sq]
            ROOK -> ROOK_PST[sq]
            QUEEN -> QUEEN_PST[sq]
            KING -> KING_PST[sq]
            else -> 0
        }
    }
}
