package su.afk.yummy.tv.core.preferences.auth

import org.json.JSONObject
import su.afk.yummy.tv.core.preferences.api.SavedYaniSessions

/** Кодирует список сессий одной записью для атомарного сохранения выбора и токенов. */
internal object SavedYaniSessionsCodec {

    fun encode(sessions: SavedYaniSessions): String {
        val tokens = JSONObject()
        sessions.tokensByUserId.forEach { (id, token) -> tokens.put(id.toString(), token) }
        return JSONObject()
            .put("activeUserId", sessions.activeUserId ?: JSONObject.NULL)
            .put("tokens", tokens)
            .toString()
    }

    fun decode(record: String): SavedYaniSessions {
        val json = JSONObject(record)
        val tokens = json.getJSONObject("tokens")
        return SavedYaniSessions(
            activeUserId = if (json.isNull("activeUserId")) null else json.getInt("activeUserId"),
            tokensByUserId = tokens.keys().asSequence().associate { it.toInt() to tokens.getString(it) },
        )
    }
}
