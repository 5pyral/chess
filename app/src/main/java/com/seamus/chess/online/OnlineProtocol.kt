package com.seamus.chess.online

import org.json.JSONArray
import org.json.JSONObject

object OnlineProtocol {
    const val LAN_PORT = 47321

    fun hello(name: String) = JSONObject().put("t", "hello").put("name", name).toString()
    fun move(uci: String) = JSONObject().put("t", "move").put("uci", uci).toString()
    fun resign() = JSONObject().put("t", "resign").toString()
    fun sync(moves: List<String>) = JSONObject().put("t", "sync").put("moves", JSONArray(moves)).toString()

    fun parse(line: String): JSONObject = JSONObject(line)
}
