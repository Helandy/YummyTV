package su.afk.yummy.tv.core.preferences.auth

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.core.preferences.api.SavedYaniSessions
import su.afk.yummy.tv.core.preferences.api.TokenStorageMode
import su.afk.yummy.tv.core.preferences.api.YaniAuthPreferences
import su.afk.yummy.tv.core.preferences.api.YaniSessionSnapshot
import java.util.Base64

/**
 * Реализация [YaniAuthPreferences] для Desktop поверх [DesktopSecretStore] (OS Keychain / 0600 fallback).
 * Переживает перезапуск приложения и поддерживает переключение между сохранёнными сессиями.
 */
class DesktopYaniAuthPreferences(private val secretStore: DesktopSecretStore) : YaniAuthPreferences {

    private val mutex = Mutex()
    private val initialSessions: SavedYaniSessions? = decodeSessions(secretStore.read(ACCOUNT_SAVED_SESSIONS))
    private val initialToken: String = secretStore.read(ACCOUNT_REFRESH_TOKEN).orEmpty()
        .ifBlank {
            initialSessions?.activeUserId?.let { initialSessions.tokensByUserId[it] }.orEmpty()
        }

    private val _activeSession = MutableStateFlow(
        YaniSessionSnapshot(
            userId = initialSessions?.activeUserId?.takeIf { initialToken.isNotBlank() },
            token = initialToken,
        ),
    )
    private val _storageMode = MutableStateFlow(secretStore.storageMode)

    override val refreshToken: Flow<String> = _activeSession.map { it.token }
    override val activeSession: Flow<YaniSessionSnapshot> = _activeSession.asStateFlow()
    override val storageMode: Flow<TokenStorageMode> = _storageMode.asStateFlow()

    override suspend fun setRefreshToken(token: String) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val trimmed = token.trim()
            if (trimmed.isEmpty()) {
                secretStore.delete(ACCOUNT_REFRESH_TOKEN)
                _activeSession.value = YaniSessionSnapshot(null, "")
            } else {
                secretStore.write(ACCOUNT_REFRESH_TOKEN, trimmed)
                val currentUserId = _activeSession.value.userId
                _activeSession.value = YaniSessionSnapshot(currentUserId, trimmed)
            }
            _storageMode.value = secretStore.storageMode
        }
    }

    override suspend fun readSavedSessions(): SavedYaniSessions? = withContext(Dispatchers.IO) {
        mutex.withLock {
            decodeSessions(secretStore.read(ACCOUNT_SAVED_SESSIONS))
        }
    }

    override suspend fun writeSavedSessions(sessions: SavedYaniSessions) = withContext(Dispatchers.IO) {
        mutex.withLock {
            secretStore.write(ACCOUNT_SAVED_SESSIONS, encodeSessions(sessions))
            val activeToken = sessions.activeUserId?.let { sessions.tokensByUserId[it] }.orEmpty()
            if (activeToken.isNotBlank()) {
                secretStore.write(ACCOUNT_REFRESH_TOKEN, activeToken)
                _activeSession.value = YaniSessionSnapshot(sessions.activeUserId, activeToken)
            } else {
                secretStore.delete(ACCOUNT_REFRESH_TOKEN)
                _activeSession.value = YaniSessionSnapshot(null, "")
            }
            _storageMode.value = secretStore.storageMode
        }
    }

    override suspend fun clearRefreshToken() = withContext(Dispatchers.IO) {
        mutex.withLock {
            secretStore.delete(ACCOUNT_REFRESH_TOKEN)
            _activeSession.value = YaniSessionSnapshot(null, "")
            _storageMode.value = secretStore.storageMode
        }
    }

    companion object {
        private const val ACCOUNT_REFRESH_TOKEN = "yani_refresh_token"
        private const val ACCOUNT_SAVED_SESSIONS = "yani_saved_activeSessions"

        internal fun encodeSessions(sessions: SavedYaniSessions): String {
            val active = sessions.activeUserId?.toString().orEmpty()
            val entries = sessions.tokensByUserId.entries.joinToString(",") { (id, token) ->
                val encoded = Base64.getEncoder().encodeToString(token.toByteArray(Charsets.UTF_8))
                "$id:$encoded"
            }
            return "$active|$entries"
        }

        internal fun decodeSessions(raw: String?): SavedYaniSessions? {
            if (raw.isNullOrBlank()) return null
            val parts = raw.split('|', limit = 2)
            if (parts.size != 2) return null
            val activeId = parts[0].toIntOrNull()
            val tokens = LinkedHashMap<Int, String>()
            if (parts[1].isNotBlank()) {
                parts[1].split(',').forEach { entry ->
                    val pair = entry.split(':', limit = 2)
                    if (pair.size != 2) return@forEach
                    val id = pair[0].toIntOrNull() ?: return@forEach
                    val token = runCatching {
                        String(Base64.getDecoder().decode(pair[1]), Charsets.UTF_8)
                    }.getOrNull()?.takeIf { it.isNotBlank() } ?: return@forEach
                    if (id > 0) tokens[id] = token
                }
            }
            val validActive = activeId?.takeIf { it in tokens }
            return runCatching { SavedYaniSessions(validActive, tokens) }.getOrNull()
        }
    }
}
