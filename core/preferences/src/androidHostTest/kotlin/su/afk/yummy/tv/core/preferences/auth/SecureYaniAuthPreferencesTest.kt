package su.afk.yummy.tv.core.preferences.auth

import android.content.Context
import android.content.SharedPreferences
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.preferences.api.SavedYaniSessions
import su.afk.yummy.tv.core.preferences.api.TokenStorageMode
import su.afk.yummy.tv.core.preferences.settings.datastore.SettingsDataStore
import su.afk.yummy.tv.core.testing.BaseUnitTest

class SecureYaniAuthPreferencesTest : BaseUnitTest() {

    @Before
    fun setUpCodec() {
        mockkObject(SavedYaniSessionsCodec)
        every { SavedYaniSessionsCodec.encode(any()) } answers {
            val sessions = firstArg<SavedYaniSessions>()
            val tokens = sessions.tokensByUserId.entries.joinToString(",") { "${it.key}=${it.value}" }
            "${sessions.activeUserId ?: "null"}|$tokens"
        }
        every { SavedYaniSessionsCodec.decode(any()) } answers {
            val parts = firstArg<String>().split("|", limit = 2)
            val activeUserId = parts[0].takeUnless { it == "null" }?.toInt()
            val tokens = parts.getOrElse(1) { "" }
                .takeIf { it.isNotEmpty() }
                ?.split(",")
                ?.associate { entry ->
                    val (id, token) = entry.split("=", limit = 2)
                    id.toInt() to token
                }
                .orEmpty()
            SavedYaniSessions(activeUserId = activeUserId, tokensByUserId = tokens)
        }
    }

    @After
    fun tearDownCodec() {
        unmockkObject(SavedYaniSessionsCodec)
    }

    @Test
    fun `repeated activeSession reads with unavailable keystore report error only once`() = runTest {
        val prefs = InMemorySharedPreferences()
        val reportedMessages = mutableListOf<String>()
        val healthy = createPreferences(prefs, keystore = fakeCipher(TokenStorageMode.KEYSTORE))
        healthy.writeSavedSessions(SavedYaniSessions(activeUserId = 42, tokensByUserId = mapOf(42 to "tok-42")))
        val savedRaw = prefs.getString("saved_accounts", null)
        assertNotNull(savedRaw)

        val broken = createPreferences(
            prefs = prefs,
            keystore = fakeCipher(TokenStorageMode.KEYSTORE, broken = true),
            onReportError = { message -> reportedMessages += message },
        )

        repeat(5) {
            val snapshot = broken.activeSession.first()
            assertEquals(0, snapshot.userId)
            assertEquals("", snapshot.token)
            assertEquals("", broken.refreshToken.first())
        }

        // Ошибка отправляется один раз из AuthTokenStorage, без спама "Failed to read active saved session".
        assertEquals(1, reportedMessages.size)
        assertTrue(reportedMessages.single().contains("Auth token cipher is unavailable on read"))
        // Запись не удалена, чтобы не потерять сессию при временном сбое Keystore.
        assertEquals(savedRaw, prefs.getString("saved_accounts", null))
    }

    @Test
    fun `readSavedSessions returns null instead of throwing when keystore is unavailable`() = runTest {
        val prefs = InMemorySharedPreferences()
        val healthy = createPreferences(prefs, keystore = fakeCipher(TokenStorageMode.KEYSTORE))
        healthy.writeSavedSessions(SavedYaniSessions(activeUserId = 7, tokensByUserId = mapOf(7 to "tok-7")))

        val broken = createPreferences(
            prefs = prefs,
            keystore = fakeCipher(TokenStorageMode.KEYSTORE, broken = true),
        )

        assertNull(broken.readSavedSessions())
    }

    @Test
    fun `writeSavedSessions recovers in fallback mode after keystore failure`() = runTest {
        val prefs = InMemorySharedPreferences()
        val healthy = createPreferences(prefs, keystore = fakeCipher(TokenStorageMode.KEYSTORE))
        healthy.writeSavedSessions(SavedYaniSessions(activeUserId = 1, tokensByUserId = mapOf(1 to "old-tok")))

        val broken = createPreferences(
            prefs = prefs,
            keystore = fakeCipher(TokenStorageMode.KEYSTORE, broken = true),
        )
        val initial = broken.activeSession.first()
        assertEquals(0, initial.userId)
        assertEquals("", initial.token)

        val newSessions = SavedYaniSessions(activeUserId = 2, tokensByUserId = mapOf(2 to "new-tok"))
        broken.writeSavedSessions(newSessions)

        assertEquals(newSessions, broken.readSavedSessions())
        val recovered = broken.activeSession.first()
        assertEquals(2, recovered.userId)
        assertEquals("new-tok", recovered.token)
    }

    @Test
    fun `corrupt saved_accounts record is cleared when keystore is healthy`() = runTest {
        val prefs = InMemorySharedPreferences().apply {
            edit().putString("saved_accounts", "*corrupt-record").commit()
        }
        val healthy = createPreferences(prefs, keystore = fakeCipher(TokenStorageMode.KEYSTORE))

        val snapshot = healthy.activeSession.first()
        assertNull(snapshot.userId)
        assertEquals("", snapshot.token)
        assertNull(prefs.getString("saved_accounts", null))
    }

    private fun createPreferences(
        prefs: InMemorySharedPreferences,
        keystore: TokenCipher,
        onReportError: (String) -> Unit = {},
    ): SecureYaniAuthPreferences {
        val context = mockk<Context> {
            every { applicationContext } returns this
            every { getSharedPreferences(any(), any()) } returns prefs
        }
        val settingsStore = mockk<SettingsDataStore>(relaxed = true) {
            coEvery { edit(any()) } returns mockk(relaxed = true)
        }
        val analyticsTracker = mockk<AnalyticsTracker>(relaxed = true) {
            every { reportError(any(), any(), any()) } answers {
                onReportError(firstArg())
            }
        }
        return SecureYaniAuthPreferences(
            context = context,
            settingsStore = settingsStore,
            analyticsTracker = analyticsTracker,
            cipherFactory = { mode ->
                if (mode == TokenStorageMode.KEYSTORE) keystore else fakeCipher(TokenStorageMode.FALLBACK)
            },
        )
    }

    private fun fakeCipher(
        mode: TokenStorageMode,
        broken: Boolean = false,
    ) = mockk<TokenCipher> {
        every { this@mockk.mode } returns mode
        every { encrypt(any()) } answers {
            check(!broken) { "cipher is unavailable" }
            "enc:${firstArg<String>()}"
        }
        every { decrypt(any()) } answers {
            check(!broken) { "cipher is unavailable" }
            val value = firstArg<String>()
            require(value.startsWith("enc:")) { "unreadable record" }
            value.removePrefix("enc:")
        }
        every { selfTest() } answers { !broken }
    }

    private class InMemorySharedPreferences : SharedPreferences {
        private val data = mutableMapOf<String, Any?>()
        private val listeners = mutableSetOf<SharedPreferences.OnSharedPreferenceChangeListener>()

        override fun getAll(): MutableMap<String, *> = data.toMutableMap()
        override fun getString(
            key: String?,
            defValue: String?,
        ): String? = data[key] as? String ?: defValue
        override fun getStringSet(
            key: String?,
            defValues: MutableSet<String>?,
        ): MutableSet<String>? = defValues
        override fun getInt(
            key: String?,
            defValue: Int,
        ): Int = data[key] as? Int ?: defValue
        override fun getLong(
            key: String?,
            defValue: Long,
        ): Long = data[key] as? Long ?: defValue
        override fun getFloat(
            key: String?,
            defValue: Float,
        ): Float = data[key] as? Float ?: defValue
        override fun getBoolean(
            key: String?,
            defValue: Boolean,
        ): Boolean = data[key] as? Boolean ?: defValue
        override fun contains(key: String?): Boolean = data.containsKey(key)

        override fun edit(): SharedPreferences.Editor = EditorImpl()

        override fun registerOnSharedPreferenceChangeListener(
            listener: SharedPreferences.OnSharedPreferenceChangeListener?,
        ) {
            if (listener != null) listeners += listener
        }

        override fun unregisterOnSharedPreferenceChangeListener(
            listener: SharedPreferences.OnSharedPreferenceChangeListener?,
        ) {
            if (listener != null) listeners -= listener
        }

        private inner class EditorImpl : SharedPreferences.Editor {
            private val updates = mutableMapOf<String, Any?>()
            private val removals = mutableSetOf<String>()
            private var clearAll = false

            override fun putString(
                key: String?,
                value: String?,
            ): SharedPreferences.Editor = apply {
                if (key != null) updates[key] = value
            }

            override fun putStringSet(
                key: String?,
                values: MutableSet<String>?,
            ): SharedPreferences.Editor = this
            override fun putInt(
                key: String?,
                value: Int,
            ): SharedPreferences.Editor = this
            override fun putLong(
                key: String?,
                value: Long,
            ): SharedPreferences.Editor = this
            override fun putFloat(
                key: String?,
                value: Float,
            ): SharedPreferences.Editor = this
            override fun putBoolean(
                key: String?,
                value: Boolean,
            ): SharedPreferences.Editor = this

            override fun remove(key: String?): SharedPreferences.Editor = apply {
                if (key != null) removals += key
            }

            override fun clear(): SharedPreferences.Editor = apply { clearAll = true }

            override fun commit(): Boolean {
                val changedKeys = mutableListOf<String>()
                if (clearAll) {
                    changedKeys += data.keys
                    data.clear()
                }
                removals.forEach { key ->
                    if (data.remove(key) != null) changedKeys += key
                }
                updates.forEach { (key, value) ->
                    if (value == null) {
                        if (data.remove(key) != null) changedKeys += key
                    } else {
                        data[key] = value
                        changedKeys += key
                    }
                }
                changedKeys.distinct().forEach { key ->
                    listeners.toList().forEach { it.onSharedPreferenceChanged(this@InMemorySharedPreferences, key) }
                }
                return true
            }

            override fun apply() {
                commit()
            }
        }
    }
}
