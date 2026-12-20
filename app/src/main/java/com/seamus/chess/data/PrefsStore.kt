package com.seamus.chess.data

import android.content.Context
import com.seamus.chess.engine.Elo

data class AppearancePrefs(
    val boardTheme: String = "classic",
    val pieceStyle: String = "classic",
    val fpsDuels: Boolean = true,
    val guestElo: Int = Elo.START,
    val guestGames: Int = 0,
)

class PrefsStore(context: Context) {
    private val prefs = context.getSharedPreferences("chess_prefs", Context.MODE_PRIVATE)

    fun load(): AppearancePrefs = AppearancePrefs(
        boardTheme = prefs.getString("board", "classic") ?: "classic",
        pieceStyle = prefs.getString("pieces", "classic") ?: "classic",
        fpsDuels = prefs.getBoolean("fps", true),
        guestElo = prefs.getInt("guestElo", Elo.START),
        guestGames = prefs.getInt("guestGames", 0),
    )

    fun save(prefsValue: AppearancePrefs) {
        prefs.edit()
            .putString("board", prefsValue.boardTheme)
            .putString("pieces", prefsValue.pieceStyle)
            .putBoolean("fps", prefsValue.fpsDuels)
            .putInt("guestElo", prefsValue.guestElo)
            .putInt("guestGames", prefsValue.guestGames)
            .apply()
    }
}
