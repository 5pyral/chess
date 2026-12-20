package com.seamus.chess.data

import android.content.Context
import com.seamus.chess.engine.Elo
import org.json.JSONObject

data class PlayerStats(
    val games: Int = 0,
    val wins: Int = 0,
    val losses: Int = 0,
    val draws: Int = 0,
    val botWins: Int = 0,
    val onlineWins: Int = 0,
    val onlineLosses: Int = 0,
    val bestBotBeaten: Int = 0,
    val elo: Int = Elo.START,
)

class StatsStore(context: Context) {
    private val prefs = context.getSharedPreferences("chess_stats", Context.MODE_PRIVATE)

    fun load(username: String): PlayerStats {
        val raw = prefs.getString(key(username), null) ?: return PlayerStats()
        val json = JSONObject(raw)
        return PlayerStats(
            games = json.optInt("games"),
            wins = json.optInt("wins"),
            losses = json.optInt("losses"),
            draws = json.optInt("draws"),
            botWins = json.optInt("botWins"),
            onlineWins = json.optInt("onlineWins"),
            onlineLosses = json.optInt("onlineLosses"),
            bestBotBeaten = json.optInt("bestBotBeaten"),
            elo = json.optInt("elo", Elo.START),
        )
    }

    fun record(
        username: String,
        won: Boolean,
        lost: Boolean,
        draw: Boolean,
        vsBot: Boolean,
        online: Boolean,
        botLevel: Int,
        opponentElo: Int?,
    ) {
        val current = load(username)
        val nextElo = if (opponentElo == null) {
            current.elo
        } else {
            Elo.next(current.elo, opponentElo, Elo.score(won, draw), current.games)
        }
        val next = current.copy(
            games = current.games + 1,
            wins = current.wins + if (won) 1 else 0,
            losses = current.losses + if (lost) 1 else 0,
            draws = current.draws + if (draw) 1 else 0,
            botWins = current.botWins + if (won && vsBot) 1 else 0,
            onlineWins = current.onlineWins + if (won && online) 1 else 0,
            onlineLosses = current.onlineLosses + if (lost && online) 1 else 0,
            bestBotBeaten = if (won && vsBot) maxOf(current.bestBotBeaten, botLevel) else current.bestBotBeaten,
            elo = nextElo,
        )
        prefs.edit().putString(
            key(username),
            JSONObject()
                .put("games", next.games)
                .put("wins", next.wins)
                .put("losses", next.losses)
                .put("draws", next.draws)
                .put("botWins", next.botWins)
                .put("onlineWins", next.onlineWins)
                .put("onlineLosses", next.onlineLosses)
                .put("bestBotBeaten", next.bestBotBeaten)
                .put("elo", next.elo)
                .toString(),
        ).apply()
    }

    private fun key(username: String) = "stats:${username.lowercase()}"
}
