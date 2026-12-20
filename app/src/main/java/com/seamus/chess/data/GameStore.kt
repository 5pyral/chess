package com.seamus.chess.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class SavedGame(
    val id: String,
    val owner: String,
    val mode: String,
    val moves: List<String>,
    val difficulty: Int,
    val botId: String?,
    val playerSide: Int,
    val resignedBy: Int,
    val updatedAt: Long,
    val finished: Boolean,
    val resultLabel: String,
)

class GameStore(context: Context) {
    private val prefs = context.getSharedPreferences("chess_games", Context.MODE_PRIVATE)

    fun list(owner: String): List<SavedGame> =
        all().filter { it.owner == owner }.sortedByDescending { it.updatedAt }

    fun unfinished(owner: String): SavedGame? =
        list(owner).firstOrNull { !it.finished && it.moves.isNotEmpty() }

    fun save(game: SavedGame) {
        val next = all().filterNot { it.id == game.id } + game
        val array = JSONArray()
        next.forEach { array.put(it.toJson()) }
        prefs.edit().putString("games", array.toString()).apply()
    }

    fun delete(id: String) {
        val array = JSONArray()
        all().filterNot { it.id == id }.forEach { array.put(it.toJson()) }
        prefs.edit().putString("games", array.toString()).apply()
    }

    private fun all(): List<SavedGame> {
        val array = JSONArray(prefs.getString("games", "[]"))
        return (0 until array.length()).map { fromJson(array.getJSONObject(it)) }
    }

    private fun SavedGame.toJson() = JSONObject()
        .put("id", id)
        .put("owner", owner)
        .put("mode", mode)
        .put("moves", JSONArray(moves))
        .put("difficulty", difficulty)
        .put("botId", botId ?: JSONObject.NULL)
        .put("playerSide", playerSide)
        .put("resignedBy", resignedBy)
        .put("updatedAt", updatedAt)
        .put("finished", finished)
        .put("resultLabel", resultLabel)

    private fun fromJson(json: JSONObject): SavedGame {
        val movesJson = json.optJSONArray("moves") ?: JSONArray()
        val moves = (0 until movesJson.length()).map { movesJson.getString(it) }
        return SavedGame(
            id = json.getString("id"),
            owner = json.optString("owner", "guest"),
            mode = json.optString("mode", "bot"),
            moves = moves,
            difficulty = json.optInt("difficulty", 32),
            botId = json.optString("botId").takeIf { it.isNotBlank() && it != "null" },
            playerSide = json.optInt("playerSide", 1),
            resignedBy = json.optInt("resignedBy"),
            updatedAt = json.optLong("updatedAt"),
            finished = json.optBoolean("finished"),
            resultLabel = json.optString("resultLabel"),
        )
    }
}
