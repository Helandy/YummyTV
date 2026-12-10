package su.afk.yummy.tv.core.preferences.auth

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.preferences.api.SavedYaniSessions
import su.afk.yummy.tv.core.preferences.api.TokenStorageMode
import su.afk.yummy.tv.core.preferences.api.YaniAuthPreferences
import su.afk.yummy.tv.core.preferences.api.YaniSessionSnapshot
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.yaniAccessTokenKey
import su.afk.yummy.tv.core.preferences.settings.datastore.SettingsDataStore
import javax.inject.Inject

/** При первом чтении once чистит легаси access-token, мигрировавший из прежних настроек. */
internal class SecureYaniAuthPreferences @Inject constructor(
    @ApplicationContext context: Context,
    private val settingsStore: SettingsDataStore,
    private val analyticsTracker: AnalyticsTracker,
    private val cipherFactory: TokenCipherFactory,
) : YaniAuthPreferences {
    private val appContext = context.applicationContext
    private val prefs: SharedPreferences by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    private val migrationMutex = Mutex()
    private val storageMutex = Mutex()
    private var legacyPreferencesCleaned = false
    private var cachedSessions: SavedYaniSessions? = null
    private val storageModeState = MutableStateFlow(readPersistedMode())

    private val storage: AuthTokenStorage by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        tokenStorage(KEY_REFRESH_TOKEN, KEY_STORAGE_MODE)
    }

    private val accountStorage: AuthTokenStorage by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        tokenStorage(KEY_SAVED_ACCOUNTS, KEY_SAVED_ACCOUNTS_MODE)
    }

    private fun tokenStorage(recordKey: String, modeKey: String) = AuthTokenStorage(
        store = prefsRecordStore(recordKey, modeKey),
        cipherFactory = cipherFactory::create,
        onStorageFailure = ::reportStorageFailure,
        onDegraded = ::trackStorageDegraded,
        removeCorruptRecord = true,
        onModeChanged = { mode ->
            if (recordKey == KEY_REFRESH_TOKEN) storageModeState.value = mode
        },
    )

    override val storageMode: Flow<TokenStorageMode> = storageModeState.asStateFlow()

    override val activeSession: Flow<YaniSessionSnapshot> = callbackFlow {
        clearLegacyTokenIfNeeded()
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == KEY_REFRESH_TOKEN || key == KEY_SAVED_ACCOUNTS) launch { trySend(readActiveSession()) }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        try {
            trySend(readActiveSession())
            awaitClose()
        } finally {
            prefs.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }
        .distinctUntilChanged { old, new -> old.userId == new.userId && old.token == new.token }
        .flowOn(Dispatchers.IO)

    override val refreshToken = activeSession.map { it.token }.distinctUntilChanged()

    override suspend fun setRefreshToken(token: String) {
        withContext(Dispatchers.IO) {
            storageMutex.withLock {
                when (val result = readSavedSessionsResultLocked()) {
                    SavedSessionsReadResult.Absent,
                    SavedSessionsReadResult.Unavailable,
                    -> check(storage.write(token))

                    is SavedSessionsReadResult.Present -> {
                        val userId = checkNotNull(result.sessions.activeUserId)
                        persistSessionsLocked(
                            SavedYaniSessions(userId, result.sessions.tokensByUserId + (userId to token)),
                        )
                    }
                }
            }
        }
    }

    override suspend fun clearRefreshToken() {
        withContext(Dispatchers.IO) {
            storageMutex.withLock { storage.clear() }
        }
    }

    override suspend fun readSavedSessions(): SavedYaniSessions? = withContext(Dispatchers.IO) {
        storageMutex.withLock {
            when (val result = readSavedSessionsResultLocked()) {
                is SavedSessionsReadResult.Present -> result.sessions
                SavedSessionsReadResult.Absent,
                SavedSessionsReadResult.Unavailable,
                -> null
            }
        }
    }

    override suspend fun writeSavedSessions(sessions: SavedYaniSessions) = withContext(Dispatchers.IO) {
        storageMutex.withLock { persistSessionsLocked(sessions) }
    }

    private fun persistSessionsLocked(sessions: SavedYaniSessions) {
        check(accountStorage.write(SavedYaniSessionsCodec.encode(sessions))) {
            "Could not persist saved account sessions"
        }
        cachedSessions = sessions
    }

    private suspend fun readSavedSessionsResultLocked(): SavedSessionsReadResult {
        cachedSessions?.let { return SavedSessionsReadResult.Present(it) }
        if (!prefs.contains(KEY_SAVED_ACCOUNTS)) return SavedSessionsReadResult.Absent
        val record = accountStorage.read()
        if (record.isBlank()) {
            // Битую запись AuthTokenStorage удалил сам (после успешного selfTest) — начинаем чисто.
            if (!prefs.contains(KEY_SAVED_ACCOUNTS)) return SavedSessionsReadResult.Absent
            // Шифр недоступен (selfTest() == false): AuthTokenStorage уже однократно отправил
            // репорт и запомнил unreadableRecord — не дублируем ошибку на каждом чтении.
            return SavedSessionsReadResult.Unavailable
        }
        return runCatching { SavedYaniSessionsCodec.decode(record) }
            .onFailure { error ->
                reportStorageFailure("Corrupt saved account sessions payload", error)
                accountStorage.clear()
            }
            .getOrNull()
            ?.also { cachedSessions = it }
            ?.let(SavedSessionsReadResult::Present)
            ?: SavedSessionsReadResult.Absent
    }

    private suspend fun readActiveSession(): YaniSessionSnapshot = storageMutex.withLock {
        val result = runCatching { readSavedSessionsResultLocked() }
            .onFailure { error ->
                if (error is kotlinx.coroutines.CancellationException) throw error
                reportStorageFailure("Failed to read active saved session", error)
            }
            .getOrElse { return@withLock YaniSessionSnapshot(0, "") }
        when (result) {
            SavedSessionsReadResult.Absent -> YaniSessionSnapshot(null, storage.read())
            SavedSessionsReadResult.Unavailable -> YaniSessionSnapshot(0, "")
            is SavedSessionsReadResult.Present -> YaniSessionSnapshot(
                result.sessions.activeUserId ?: 0,
                result.sessions.tokensByUserId[result.sessions.activeUserId].orEmpty(),
            )
        }
    }

    private suspend fun clearLegacyTokenIfNeeded() {
        migrationMutex.withLock {
            if (legacyPreferencesCleaned) return
            settingsStore.edit { it.remove(yaniAccessTokenKey) }
            legacyPreferencesCleaned = true
        }
    }

    private fun prefsRecordStore(recordKey: String, modeKey: String) = object : TokenRecordStore {
        override fun readRecord(): String? = prefs.getString(recordKey, null)

        override fun writeRecord(record: String) {
            val edit = prefs.edit().putString(recordKey, record)
            if (recordKey == KEY_SAVED_ACCOUNTS) edit.remove(KEY_REFRESH_TOKEN)
            check(edit.commit())
        }

        override fun removeRecord() {
            check(prefs.edit().remove(recordKey).commit())
        }

        override fun readMode(): TokenStorageMode = readPersistedMode(modeKey)

        override fun writeMode(mode: TokenStorageMode) {
            prefs.edit().putString(modeKey, mode.name).apply()
        }
    }

    private fun readPersistedMode(modeKey: String = KEY_STORAGE_MODE): TokenStorageMode =
        prefs.getString(modeKey, null)
            ?.let { name -> TokenStorageMode.entries.firstOrNull { it.name == name } }
            ?: TokenStorageMode.KEYSTORE

    /** Отказ keystore при успешном запасном режиме — событие, а не ошибка: токен сохранён. */
    private fun trackStorageDegraded(message: String, error: Throwable?) {
        runCatching {
            analyticsTracker.track(
                STORAGE_DEGRADED_EVENT,
                mapOf(
                    "message" to message,
                    "device" to "${Build.MANUFACTURER}/${Build.MODEL}/${Build.DEVICE}",
                    "sdk" to Build.VERSION.SDK_INT.toString(),
                    "error" to error?.javaClass?.simpleName.orEmpty(),
                ),
            )
        }
    }

    /** Прошивка важнее стектрейса: по ней видно, что отказ keystore — не единичный случай. */
    private fun reportStorageFailure(message: String, error: Throwable?) {
        val details = buildString {
            append(message)
            append(" | ").append(Build.MANUFACTURER).append('/').append(Build.MODEL)
            append('/').append(Build.DEVICE)
            append(" sdk=").append(Build.VERSION.SDK_INT)
            append(" fingerprint=").append(Build.FINGERPRINT)
        }
        // Репорт не должен ронять поток токена: исключение отсюда прилетело бы в
        // SupervisorJob-скоуп YaniRequestHeaderCache и убило бы процесс.
        runCatching {
            analyticsTracker.reportError(
                details,
                error ?: IllegalStateException(message),
                STORAGE_GROUP,
            )
        }
    }

    private sealed interface SavedSessionsReadResult {
        data object Absent : SavedSessionsReadResult
        data object Unavailable : SavedSessionsReadResult
        data class Present(val sessions: SavedYaniSessions) : SavedSessionsReadResult
    }

    companion object {
        private const val PREFS_NAME = "yani_auth_secure_preferences"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_STORAGE_MODE = "token_storage_mode"
        private const val KEY_SAVED_ACCOUNTS = "saved_accounts"
        private const val KEY_SAVED_ACCOUNTS_MODE = "saved_accounts_mode"
        private const val STORAGE_DEGRADED_EVENT = "auth_token_storage_degraded"
        private const val STORAGE_GROUP = "auth_token_storage"
    }
}
