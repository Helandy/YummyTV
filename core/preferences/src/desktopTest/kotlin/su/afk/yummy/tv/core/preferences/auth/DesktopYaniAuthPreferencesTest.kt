package su.afk.yummy.tv.core.preferences.auth

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import su.afk.yummy.tv.core.preferences.api.SavedYaniSessions
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DesktopYaniAuthPreferencesTest {

    @Test
    fun persistsTokenAndSessionsAcrossRestarts() = runTest {
        val dir = Files.createTempDirectory("yummy-auth-test")
        val secretsFile = dir.resolve(".secrets").toFile()
        try {
            val first = DesktopYaniAuthPreferences(FileDesktopSecretStore(secretsFile))
            first.writeSavedSessions(
                SavedYaniSessions(
                    activeUserId = 42,
                    tokensByUserId = mapOf(
                        42 to "tok-42",
                        7 to "tok-7",
                    ),
                ),
            )
            assertEquals("tok-42", first.refreshToken.first())
            assertEquals(42, first.activeSession.first().userId)

            val restarted = DesktopYaniAuthPreferences(FileDesktopSecretStore(secretsFile))
            assertEquals("tok-42", restarted.refreshToken.first())
            assertEquals(42, restarted.activeSession.first().userId)
            val sessions = restarted.readSavedSessions()
            assertEquals(42, sessions?.activeUserId)
            assertEquals(mapOf(42 to "tok-42", 7 to "tok-7"), sessions?.tokensByUserId)

            restarted.clearRefreshToken()
            assertEquals("", restarted.refreshToken.first())
            assertNull(restarted.activeSession.first().userId)
        } finally {
            dir.toFile().deleteRecursively()
        }
    }
}
