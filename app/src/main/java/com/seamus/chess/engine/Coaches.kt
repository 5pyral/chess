package com.seamus.chess.engine

data class Coach(
    val id: String,
    val name: String,
    val focus: String,
    val level: Int,
)

data class CoachLook(
    val coachId: String,
    val boardId: String,
    val boardName: String,
    val pieceId: String,
    val pieceName: String,
    val effectName: String,
)

data class CoachHint(
    val coachId: String,
    val from: Int,
    val to: Int,
    val san: String,
    val text: String,
)

data class LiveReview(
    val coachId: String,
    val playedSan: String,
    val bestSan: String,
    val grade: String,
    val text: String,
)

object Coaches {
    val all = listOf(
        Coach("mira", "Mira Calder", "Openings", 48),
        Coach("otto", "Otto Brindle", "Tactics", 62),
        Coach("sable", "Sable Quinn", "Endgames", 70),
        Coach("nia", "Nia Voss", "Attack", 66),
        Coach("bram", "Bram Ellison", "Defense", 58),
        Coach("lumen", "Lumen Hart", "Combinations", 64),
        Coach("james", "King James", "Practical play", 120),
        Coach("gotham", "Gotham", "Attack", 64),
    )

    fun byId(id: String?): Coach {
        val key = if (id == "seamus") "james" else id
        return all.firstOrNull { it.id == key } ?: all.first()
    }

    fun lookFor(id: String?): CoachLook {
        val coach = byId(id)
        return looks.first { it.coachId == coach.id }
    }

    private val looks = listOf(
        CoachLook("mira", "mira-light", "First Light", "mira-dawn", "Dawn pieces", "Dawn rays"),
        CoachLook("otto", "otto-cross", "Crossfire", "otto-spark", "Spark pieces", "Spark storm"),
        CoachLook("sable", "sable-quiet", "Long Quiet", "sable-crescent", "Crescent pieces", "Silver mist"),
        CoachLook("nia", "nia-current", "Red Current", "nia-rush", "Rush pieces", "Hearth fire"),
        CoachLook("bram", "bram-keep", "Stonekeep", "bram-shield", "Shield pieces", "Keep dust"),
        CoachLook("lumen", "lumen-prism", "Prism Court", "lumen-facet", "Facet pieces", "Prism beams"),
        CoachLook("james", "james-ink", "Crown Ink", "james-crown", "Ink crown pieces", "Crown light"),
        CoachLook("gotham", "gotham-lantern", "Rook Lantern", "gotham-marks", "Rook eye pieces", "Black flames"),
    )

    fun hintLimits(coach: Coach): SearchLimits =
        if (coach.id == "james") SearchLimits(maxDepth = 7, timeMs = 2800)
        else SearchLimits(maxDepth = 3, timeMs = 450)

    fun reviewLimits(coach: Coach): SearchLimits =
        if (coach.id == "james") SearchLimits(maxDepth = 6, timeMs = 2200)
        else SearchLimits(maxDepth = 3, timeMs = 350)

    fun replyLimits(coach: Coach): SearchLimits =
        if (coach.id == "james") SearchLimits(maxDepth = 5, timeMs = 1400)
        else SearchLimits(maxDepth = 2, timeMs = 220)

    fun hint(board: Board, coach: Coach, search: Search = Search()): CoachHint? {
        val result = search.search(board, hintLimits(coach))
        val move = result.move ?: return null
        val san = Notation.san(board, move)
        return CoachHint(coach.id, move.from, move.to, san, hintText(coach, san, board.inCheck()))
    }

    fun liveReview(before: Board, played: Move, coach: Coach, search: Search = Search()): LiveReview {
        val best = search.search(before, reviewLimits(coach))
        val bestMove = best.move
        val bestSan = if (bestMove != null) Notation.san(before, bestMove) else Notation.san(before, played)
        val playedSan = Notation.san(before, played)
        val afterBest = before.copy()
        if (bestMove != null) afterBest.apply(bestMove)
        val afterPlayed = before.copy()
        afterPlayed.apply(played)
        val bestScore = best.score
        val playedScore = if (afterPlayed.generateLegalMoves().isEmpty() && afterPlayed.inCheck()) {
            Search.MATE
        } else {
            -search.search(afterPlayed, replyLimits(coach)).score
        }
        val same = bestMove != null && bestMove.from == played.from && bestMove.to == played.to && bestMove.promotion == played.promotion
        val loss = if (same) 0 else (bestScore - playedScore).coerceAtLeast(0)
        val grade = when {
            same || loss <= 12 -> "perfect"
            loss <= 45 -> "well"
            loss <= 110 -> "inaccuracy"
            loss <= 240 -> "mistake"
            else -> "blunder"
        }
        return LiveReview(coach.id, playedSan, bestSan, grade, reviewText(coach, playedSan, bestSan, grade))
    }

    private fun hintText(coach: Coach, san: String, inCheck: Boolean): String {
        val lead = if (inCheck) "Your king is in check. " else ""
        return lead + when (coach.id) {
            "mira" -> "I would look at $san. It keeps the pieces coordinated."
            "otto" -> "Tactics first: $san asks a concrete question."
            "sable" -> "Think long term. $san improves the position without rushing."
            "nia" -> "Keep the initiative. $san puts pressure where it matters."
            "bram" -> "Stay solid. $san covers the important squares."
            "lumen" -> "Look for a combination. $san opens a lively line."
            "james" -> "Keep a clear plan. $san gets the pieces working together."
            "gotham" -> "Attack with $san. Make the opponent answer a threat."
            else -> "Look for a combination. $san opens a lively line."
        }
    }

    private fun reviewText(coach: Coach, played: String, best: String, grade: String): String {
        val verdict = when (grade) {
            "perfect" -> "$played matches the line I wanted."
            "well" -> "$played is close. $best was a touch cleaner."
            "inaccuracy" -> "$played is playable, but $best keeps more of the position."
            "mistake" -> "$played gives something away. I preferred $best."
            else -> "$played is a serious slip. The better try was $best."
        }
        val tail = when (coach.id) {
            "mira" -> " Check development before the next pawn move."
            "otto" -> " Scan for checks and captures before you settle."
            "sable" -> " Ask what the kings and pawns will do later."
            "nia" -> " If you attack, keep your own king covered."
            "bram" -> " Repair loose pieces before you start a new plan."
            "lumen" -> " After that, look for a follow-up tactic."
            "james" -> " Next, check the plan before you rush a capture."
            "gotham" -> " Next, keep the initiative and watch the enemy king."
            else -> " After that, look for a follow-up tactic."
        }
        return "$verdict$tail"
    }
}
