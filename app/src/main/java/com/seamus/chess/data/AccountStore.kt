package com.seamus.chess.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom

data class Account(
    val username: String,
)

class AccountStore(context: Context) {
    private val prefs = context.getSharedPreferences("chess_accounts", Context.MODE_PRIVATE)

    fun currentUser(): String? = prefs.getString("session", null)

    fun register(username: String, password: String): Result<Account> {
        val name = username.trim()
        if (name.length < 3) return Result.failure(IllegalArgumentException("Username needs at least 3 characters."))
        if (password.length < 4) return Result.failure(IllegalArgumentException("Password needs at least 4 characters."))
        val users = users()
        val taken = (0 until users.length()).any { users.getJSONObject(it).getString("username").equals(name, ignoreCase = true) }
        if (taken) {
            return Result.failure(IllegalArgumentException("That username is already taken on this device."))
        }
        val salt = randomSalt()
        users.put(
            JSONObject()
                .put("username", name)
                .put("salt", salt)
                .put("hash", hash(password, salt)),
        )
        prefs.edit().putString("users", users.toString()).putString("session", name).apply()
        return Result.success(Account(name))
    }

    fun login(username: String, password: String): Result<Account> {
        val name = username.trim()
        val user = (0 until users().length())
            .map { users().getJSONObject(it) }
            .firstOrNull { it.getString("username").equals(name, ignoreCase = true) }
            ?: return Result.failure(IllegalArgumentException("No account with that username on this device."))
        if (user.getString("hash") != hash(password, user.getString("salt"))) {
            return Result.failure(IllegalArgumentException("Wrong password."))
        }
        prefs.edit().putString("session", user.getString("username")).apply()
        return Result.success(Account(user.getString("username")))
    }

    fun logout() {
        prefs.edit().remove("session").apply()
    }

    private fun users(): JSONArray = JSONArray(prefs.getString("users", "[]"))

    companion object {
        fun hash(password: String, salt: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
            val bytes = digest.digest("$salt:$password".toByteArray())
            return bytes.joinToString("") { "%02x".format(it) }
        }

        private fun randomSalt(): String {
            val bytes = ByteArray(16)
            SecureRandom().nextBytes(bytes)
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }
}
