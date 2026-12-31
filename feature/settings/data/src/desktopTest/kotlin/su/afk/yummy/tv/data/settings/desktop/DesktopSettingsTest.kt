package su.afk.yummy.tv.data.settings.desktop

import okio.Path.Companion.toPath
import su.afk.yummy.tv.core.preferences.auth.InMemoryDesktopSecretStore
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class DesktopSettingsTest {
    @Test
    fun persistOptionsInDataStoreAndTokensInKeychainOnly() {
        val dir = Files.createTempDirectory("yummy-settings-test")
        val file = dir.resolve("app_settings.preferences_pb").toFile()
        val path = file.absolutePath.toPath()
        val secretStore = InMemoryDesktopSecretStore()
        try {
            val settings = createDesktopSettings(path, secretStore) { null }
            settings.update {
                copy(
                    theme = "themeLight",
                    cardSize = 176,
                    interfaceLanguage = "uk",
                    mirrorBaseUrl = "https://mirror.example.org",
                    mirrorHeaderName = "X-Mirror",
                    mirrorToken = "private-mirror",
                    applicationToken = "private-app",
                )
            }
            assertFailsWith<IllegalArgumentException> {
                settings.update { copy(mirrorBaseUrl = "http://insecure.example.org") }
            }
            assertFailsWith<IllegalArgumentException> {
                settings.update { copy(mirrorBaseUrl = "https://example.org?token=secret") }
            }

            val saved = createDesktopSettings(path, secretStore) { null }.state.value
            assertEquals("uk", saved.interfaceLanguage)
            assertEquals("ru", saved.language)
            assertFailsWith<IllegalArgumentException> { settings.update { copy(interfaceLanguage = "invalid") } }
            assertEquals(176, saved.cardSize)
            assertEquals("themeLight", saved.theme)
            assertEquals("https://mirror.example.org", saved.mirrorBaseUrl)
            assertEquals("private-mirror", saved.mirrorToken)
            assertEquals("private-app", saved.applicationToken)
            assertTrue(!file.readText(Charsets.ISO_8859_1).contains("private-"))
        } finally {
            dir.toFile().deleteRecursively()
        }
    }
}
