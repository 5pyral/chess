package com.seamus.chess.data

import android.content.Context

data class AppearancePrefs(
    val boardTheme: String = "classic",
    val pieceStyle: String = "classic",
)

class PrefsStore(context: Context) {
    private val prefs = context.getSharedPreferences("chess_prefs", Context.MODE_PRIVATE)

    fun load(): AppearancePrefs = AppearancePrefs(
        boardTheme = prefs.getString("board", "classic") ?: "classic",
        pieceStyle = prefs.getString("pieces", "classic") ?: "classic",
    )

    fun save(prefsValue: AppearancePrefs) {
        prefs.edit()
            .putString("board", prefsValue.boardTheme)
            .putString("pieces", prefsValue.pieceStyle)
            .apply()
    }
}
