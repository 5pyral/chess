package com.seamus.chess.engine

import kotlin.math.pow
import kotlin.math.roundToInt

object Elo {
    const val START = 800
    const val ONLINE_OPPONENT = 1200

    fun botRating(level: Int): Int = 400 + level.coerceIn(0, 100) * 18

    fun expected(player: Int, opponent: Int): Double =
        1.0 / (1.0 + 10.0.pow((opponent - player) / 400.0))

    fun kFactor(gamesPlayed: Int): Int = if (gamesPlayed < 30) 32 else 16

    fun next(player: Int, opponent: Int, score: Double, gamesPlayed: Int): Int {
        val updated = player + kFactor(gamesPlayed) * (score - expected(player, opponent))
        return updated.roundToInt().coerceIn(100, 3000)
    }

    fun score(won: Boolean, draw: Boolean): Double = when {
        won -> 1.0
        draw -> 0.5
        else -> 0.0
    }
}
