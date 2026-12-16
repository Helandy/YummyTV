package su.afk.yummy.tv.core.preferences.api

/** Единая запись для выбора аккаунта и его токена. */
class SavedYaniSessions(
    val activeUserId: Int?,
    val tokensByUserId: Map<Int, String>,
) {
    init {
        require(tokensByUserId.all { (id, token) -> id > 0 && token.isNotBlank() })
        require(activeUserId == null || activeUserId in tokensByUserId)
    }
}
