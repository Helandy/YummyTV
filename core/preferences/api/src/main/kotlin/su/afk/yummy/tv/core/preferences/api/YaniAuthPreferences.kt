package su.afk.yummy.tv.core.preferences.api

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Secure storage of the Yani refresh token — SharedPreferences + AndroidKeystore AES/GCM,
 * not DataStore, because the token must stay encrypted at rest. На прошивках с нерабочим
 * keymaster хранилище понижается до [TokenStorageMode.FALLBACK], иначе вход невозможен.
 */
interface YaniAuthPreferences {

    val refreshToken: Flow<String>

    val activeSession: Flow<YaniSessionSnapshot>
        get() = refreshToken.map { YaniSessionSnapshot(null, it) }

    /** Текущий режим хранения — нужен для диагностики на прошивках со сломанным Keystore. */
    val storageMode: Flow<TokenStorageMode>

    suspend fun setRefreshToken(token: String)

    suspend fun readSavedSessions(): SavedYaniSessions?

    suspend fun writeSavedSessions(sessions: SavedYaniSessions)

    suspend fun clearRefreshToken()
}
