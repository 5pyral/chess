package com.seamus.chess.engine

enum class MoveGrade { PERFECT, GOOD, INACCURACY, MISTAKE, BLUNDER }

data class ReviewedMove(
    val moveNumber: Int,
    val san: String,
    val bestSan: String,
    val fenBefore: String,
    val evalBeforeCp: Int,
    val evalAfterCp: Int,
    val lossCp: Int,
    val grade: MoveGrade,
    val pv: List<String>,
    val byPlayer: Boolean = true,
    val side: Int = WHITE,
)

data class GameReview(
    val headline: String,
    val howYouCouldHaveWon: String,
    val turningPointSan: String,
    val betterLine: List<String>,
    val doBetter: List<ReviewedMove>,
    val playedWell: List<ReviewedMove>,
    val playedPerfectly: List<ReviewedMove>,
    val moves: List<ReviewedMove>,
)

object ReviewEngine {
    private val analysisLimits = SearchLimits(maxDepth = 3, timeMs = 280, noiseCp = 0, aggression = 0)

    fun analyze(
        game: Game,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
        cancelled: () -> Boolean = { false },
    ): GameReview {
        val playedMoves = game.played
        val reviewed = ArrayList<ReviewedMove>()
        val search = Search()
        playedMoves.forEachIndexed { index, played ->
            if (cancelled()) return emptyReview("Review cancelled.")
            onProgress(index, playedMoves.size)
            val before = Board.fromFen(played.fenBefore)
            val mover = played.side
            val best = search.search(before, analysisLimits)
            val bestMove = best.move
            val bestScore = if (before.side == mover) best.score else -best.score
            val after = before.copy()
            after.apply(played.move)
            val afterResult = if (after.generateLegalMoves().isEmpty()) {
                val terminal = after.result()
                val score = when {
                    terminal.winner() == mover -> Search.MATE
                    terminal.winner() == -mover -> -Search.MATE
                    else -> 0
                }
                SearchResult(null, score, 0, emptyList(), 0)
            } else {
                search.search(after, analysisLimits)
            }
            val playedScore = if (after.side == mover) afterResult.score else -afterResult.score
            val sameAsBest = bestMove != null &&
                bestMove.from == played.move.from &&
                bestMove.to == played.move.to &&
                bestMove.promotion == played.move.promotion
            val loss = if (sameAsBest) 0 else (bestScore - playedScore).coerceAtLeast(0)
            val grade = gradeFor(loss, sameAsBest, bestScore, playedScore)
            val bestSan = if (bestMove != null) Notation.san(before, bestMove) else played.san
            val pvMoves = if (bestMove != null) listOf(bestMove) + best.pv.drop(1) else emptyList()
            reviewed.add(
                ReviewedMove(
                    moveNumber = index / 2 + 1,
                    san = played.san,
                    bestSan = bestSan,
                    fenBefore = played.fenBefore,
                    evalBeforeCp = bestScore,
                    evalAfterCp = playedScore,
                    lossCp = loss,
                    grade = grade,
                    pv = Notation.pvSan(before, pvMoves, 5),
                    byPlayer = mover == game.playerSide,
                    side = mover,
                ),
            )
        }
        onProgress(playedMoves.size, playedMoves.size)
        return buildReview(game, reviewed)
    }

    private fun gradeFor(loss: Int, sameAsBest: Boolean, bestScore: Int, playedScore: Int): MoveGrade {
        if (sameAsBest || loss <= 12) return MoveGrade.PERFECT
        if (bestScore > Search.MATE - 500 && playedScore < Search.MATE - 500) return MoveGrade.BLUNDER
        if (playedScore < -Search.MATE + 500 && bestScore > -200) return MoveGrade.BLUNDER
        return when {
            loss <= 45 -> MoveGrade.GOOD
            loss <= 110 -> MoveGrade.INACCURACY
            loss <= 240 -> MoveGrade.MISTAKE
            else -> MoveGrade.BLUNDER
        }
    }

    private fun buildReview(game: Game, moves: List<ReviewedMove>): GameReview {
        val playerMoves = moves.filter { it.byPlayer }
        val perfect = moves.filter { it.grade == MoveGrade.PERFECT }
        val well = moves.filter { it.grade == MoveGrade.GOOD }
        val worse = moves.filter { it.grade == MoveGrade.INACCURACY || it.grade == MoveGrade.MISTAKE || it.grade == MoveGrade.BLUNDER }
        val turning = playerMoves.maxByOrNull { swing(it) }
        val lastWinning = playerMoves.lastOrNull { it.evalBeforeCp >= 80 }
        val lastHoldable = playerMoves.lastOrNull { it.evalBeforeCp >= -40 }
        val focus = when {
            turning != null && turning.lossCp >= 80 -> turning
            lastWinning != null -> lastWinning
            lastHoldable != null -> lastHoldable
            else -> playerMoves.lastOrNull()
        }
        val how = describeTurningPoint(game, focus, lastWinning, lastHoldable)
        val headline = when {
            game.result() == GameResult.WHITE_WIN || game.result() == GameResult.BLACK_WIN ->
                if (game.resignedBy == game.playerSide) "You resigned. The review follows every move from both sides."
                else "Checkmate. The review follows every move from both sides."
            else -> "The game is over. The review follows every move from both sides."
        }
        return GameReview(
            headline = headline,
            howYouCouldHaveWon = how,
            turningPointSan = focus?.san ?: "",
            betterLine = focus?.pv ?: emptyList(),
            doBetter = worse.sortedByDescending { it.lossCp },
            playedWell = well,
            playedPerfectly = perfect,
            moves = moves,
        )
    }

    private fun swing(move: ReviewedMove): Int = (move.evalBeforeCp - move.evalAfterCp).coerceAtLeast(move.lossCp)

    private fun describeTurningPoint(
        game: Game,
        focus: ReviewedMove?,
        lastWinning: ReviewedMove?,
        lastHoldable: ReviewedMove?,
    ): String {
        if (focus == null) {
            return "There were no player moves to analyze."
        }
        val before = pawns(focus.evalBeforeCp)
        val after = pawns(focus.evalAfterCp)
        val line = if (focus.pv.isNotEmpty()) focus.pv.joinToString(" ") else focus.bestSan
        return when {
            lastWinning != null && lastWinning.lossCp >= 80 ->
                "On move ${lastWinning.moveNumber} you were still better (${pawns(lastWinning.evalBeforeCp)}). " +
                    "${lastWinning.san} dropped the evaluation to ${pawns(lastWinning.evalAfterCp)}. " +
                    "The engine's line was $line, starting with ${lastWinning.bestSan}."
            focus.evalBeforeCp >= 80 ->
                "You were winning before ${focus.san} (move ${focus.moveNumber}, $before). " +
                    "After that move the evaluation was $after. Play $line instead."
            focus.evalBeforeCp >= -40 ->
                "The last holdable position was move ${focus.moveNumber}, before ${focus.san} ($before). " +
                    "That move left you at $after. A tougher defense was $line."
            lastHoldable == null ->
                "The engine never had you equal or better after the opening phase. " +
                    "The costliest moment was move ${focus.moveNumber}: ${focus.san} instead of ${focus.bestSan}, " +
                    "changing $before to $after. Study $line."
            else ->
                "Move ${focus.moveNumber}, ${focus.san}, was the largest swing ($before to $after). " +
                    "The better try was ${focus.bestSan}: $line."
        }
    }

    fun pawns(cp: Int): String {
        if (cp > Search.MATE - 500) return "mate for the mover"
        if (cp < -Search.MATE + 500) return "mate against the mover"
        val value = cp / 100.0
        val sign = if (value > 0) "+" else ""
        return "$sign${"%.1f".format(value)}"
    }

    fun gradeLabel(grade: MoveGrade): String = when (grade) {
        MoveGrade.PERFECT -> "perfect"
        MoveGrade.GOOD -> "well"
        MoveGrade.INACCURACY -> "inaccuracy"
        MoveGrade.MISTAKE -> "mistake"
        MoveGrade.BLUNDER -> "blunder"
    }

    private fun emptyReview(message: String) = GameReview(
        headline = message,
        howYouCouldHaveWon = message,
        turningPointSan = "",
        betterLine = emptyList(),
        doBetter = emptyList(),
        playedWell = emptyList(),
        playedPerfectly = emptyList(),
        moves = emptyList(),
    )
}
