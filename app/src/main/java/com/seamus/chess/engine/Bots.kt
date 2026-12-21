package com.seamus.chess.engine

data class Strength(
    val level: Int,
    val label: String,
    val depth: Int,
    val timeMs: Long,
    val randomChance: Double,
    val slackCp: Int,
    val noiseCp: Int,
)

data class NamedBot(
    val id: String,
    val name: String,
    val level: Int,
    val blurb: String,
    val gothamStyle: Boolean = false,
)

object Bots {
    val named = listOf(
        NamedBot("rookie", "Rookie", 8, "Hangs pieces and barely looks ahead."),
        NamedBot("club", "Club Player", 32, "Solid club moves with occasional slips."),
        NamedBot(
            id = "seamus",
            name = "Seamus",
            level = 52,
            blurb = "Practical play, a clear plan, and a patient king.",
        ),
        NamedBot(
            id = "gotham",
            name = "Gotham",
            level = 64,
            blurb = "Attacking commentary opponent. Original character, not affiliated with GothamChess.",
            gothamStyle = true,
        ),
        NamedBot("master", "Master", 84, "Deep calculation and few gifts."),
        NamedBot("grandmaster", "Grandmaster", 100, "Longest think and the sharpest replies."),
    )

    fun strengthFor(level: Int): Strength {
        val clamped = level.coerceIn(0, 100)
        val t = clamped / 100.0
        val depth = 1 + (t * 4.0).toInt()
        val timeMs = (140 + t * 2860).toLong()
        val randomChance = (1.0 - t) * 0.42
        val slackCp = ((1.0 - t) * 160).toInt()
        val noiseCp = ((1.0 - t) * 40).toInt()
        val label = when {
            clamped < 20 -> "Rookie"
            clamped < 40 -> "Casual"
            clamped < 60 -> "Club"
            clamped < 80 -> "Strong"
            clamped < 95 -> "Master"
            else -> "Grandmaster"
        }
        return Strength(clamped, label, depth.coerceIn(1, 5), timeMs, randomChance, slackCp, noiseCp)
    }

    fun namedForLevel(level: Int): NamedBot? = named.firstOrNull { it.level == level }

    fun chooseMove(
        board: Board,
        level: Int,
        gothamStyle: Boolean,
        search: Search,
        random: kotlin.random.Random = kotlin.random.Random.Default,
    ): Pair<Move?, SearchResult> {
        val strength = strengthFor(level)
        val legal = board.generateLegalMoves()
        if (legal.isEmpty()) return null to SearchResult(null, 0, 0, emptyList(), 0)
        if (random.nextDouble() < strength.randomChance) {
            val move = legal.random(random)
            return move to SearchResult(move, 0, 0, listOf(move), 0)
        }
        val limits = SearchLimits(
            maxDepth = strength.depth,
            timeMs = strength.timeMs,
            noiseCp = strength.noiseCp,
            aggression = if (gothamStyle) 10 else 0,
        )
        val scored = search.scoreMoves(board, limits)
        if (scored.isEmpty()) {
            val fallback = search.search(board, limits)
            return fallback.move to fallback
        }
        val best = scored.first().second
        val pool = scored.filter { best - it.second <= strength.slackCp }.ifEmpty { scored.take(1) }
        val chosen = if (gothamStyle) {
            pool.maxBy { (move, score) -> score + gothamBias(board, move) }
        } else {
            pool.random(random)
        }
        val result = SearchResult(chosen.first, chosen.second, strength.depth, listOf(chosen.first), 0)
        return chosen.first to result
    }

    private fun gothamBias(board: Board, move: Move): Int {
        var bias = 0
        if (move.captured != 0) bias += 18 + pieceType(move.captured) * 2
        if (move.promotion != 0) bias += 12
        val next = board.copy()
        next.apply(move)
        if (next.inCheck()) bias += 28
        val enemyKing = next.kingSquare(next.side)
        if (enemyKing >= 0) {
            val dist = kotlin.math.abs(fileOf(move.to) - fileOf(enemyKing)) +
                kotlin.math.abs(rankOf(move.to) - rankOf(enemyKing))
            bias += (6 - dist).coerceAtLeast(0) * 4
        }
        if (pieceType(board.squares[move.from]) == PAWN) {
            val advance = if (board.side == WHITE) rankOf(move.to) else 7 - rankOf(move.to)
            bias += advance
        }
        return bias
    }

    fun commentary(
        boardAfter: Board,
        move: Move,
        botSide: Int,
        playerJustMoved: Boolean,
        random: kotlin.random.Random = kotlin.random.Random.Default,
    ): String {
        val lines = when {
            boardAfter.result().winner() == botSide -> WIN_LINES
            boardAfter.inCheck() && !playerJustMoved -> CHECK_LINES
            move.captured != 0 && !playerJustMoved -> CAPTURE_LINES
            playerJustMoved && move.captured != 0 -> PLAYER_CAPTURE_LINES
            playerJustMoved -> PLAYER_QUIET_LINES
            else -> QUIET_LINES
        }
        return lines.random(random)
    }

    private val CHECK_LINES = listOf(
        "Check. Your king has to answer that before anything else.",
        "That's the tempo I wanted. Deal with the king first.",
        "King's in the conversation now. Let's see the defense.",
    )
    private val CAPTURE_LINES = listOf(
        "I'll take that. Material first, lecture later.",
        "Free piece energy. Don't leave those hanging.",
        "Thanks for the gift. Now the position is easier to attack.",
    )
    private val QUIET_LINES = listOf(
        "Quiet move, loud idea. Watch the diagonals.",
        "I'm bringing another piece toward your king.",
        "Development with a threat behind it. Your move.",
        "Center first, then the attack writes itself.",
    )
    private val PLAYER_CAPTURE_LINES = listOf(
        "Okay, you took something. Now prove it was worth the time.",
        "Capture accepted. I'm looking at the counterattack.",
    )
    private val PLAYER_QUIET_LINES = listOf(
        "Interesting. Not the most ambitious try.",
        "I'll allow it, unless you just loosened the king.",
        "Solid enough. Now I get to ask a harder question.",
    )
    private val WIN_LINES = listOf(
        "That's mate. The attack landed.",
        "Game. Next time keep more defenders around the king.",
    )
}
