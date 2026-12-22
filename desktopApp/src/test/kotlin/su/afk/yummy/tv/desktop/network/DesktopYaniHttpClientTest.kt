package su.afk.yummy.tv.desktop.network

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import okio.Path.Companion.toPath
import org.koin.dsl.koinApplication
import su.afk.yummy.tv.core.model.settings.YaniContentLanguage
import su.afk.yummy.tv.core.network.yani.buildDesktopYaniHttpClient
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.api.YaniAuthPreferences
import su.afk.yummy.tv.core.preferences.auth.InMemoryDesktopSecretStore
import su.afk.yummy.tv.core.preferences.settings.datastore.desktopPreferencesModule
import su.afk.yummy.tv.data.settings.desktop.createDesktopSettings
import su.afk.yummy.tv.data.settings.repository.DefaultClientPreferencesRepository
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DesktopYaniHttpClientTest {

    @Test
    fun attachesYaniHeadersRetriesGet503AndThrowsOn401() = runBlocking {
        val dir = Files.createTempDirectory("yummy-http-test")
        val settingsPath = dir.resolve("app_settings.preferences_pb").toAbsolutePath().toString().toPath()
        val secretStore = InMemoryDesktopSecretStore()
        val koinApp = koinApplication {
            modules(desktopPreferencesModule(filePath = settingsPath, secretStore = secretStore))
        }
        val scope = CoroutineScope(SupervisorJob())
        try {
            val accountStore = koinApp.koin.get<YaniAccountSettingsStore>()
            val authPrefs = koinApp.koin.get<YaniAuthPreferences>()
            val clientSettings = createDesktopSettings(
                dataStore = koinApp.koin.get(),
                preferences = DefaultClientPreferencesRepository(koinApp.koin.get(), accountStore),
                secretStore = secretStore,
                env = { null },
            )
            authPrefs.setRefreshToken("secret-refresh")
            clientSettings.update {
                copy(
                    language = YaniContentLanguage.UKRAINIAN.apiCode,
                    applicationToken = "app-token-123",
                )
            }

            var capturedAuth: String? = null
            var capturedApp: String? = null
            var capturedLang: String? = null
            val attempts = AtomicInteger(0)

            val writes = AtomicInteger()
            val engine = MockEngine { request ->
                if (request.method == HttpMethod.Post) {
                    writes.incrementAndGet()
                    return@MockEngine respond("unavailable", HttpStatusCode.ServiceUnavailable)
                }
                if (request.url.encodedPath == "/unauthorized") {
                    return@MockEngine respond(
                        content = """{"error":"unauthorized"}""",
                        status = HttpStatusCode.Unauthorized,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }
                if (attempts.incrementAndGet() == 1) {
                    return@MockEngine respond("", HttpStatusCode.ServiceUnavailable)
                }
                capturedAuth = request.headers[HttpHeaders.Authorization]
                capturedApp = request.headers["X-Application"]
                capturedLang = request.headers["Lang"]
                respond(
                    content = """{"response":[]}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }

            val client = buildDesktopYaniHttpClient(
                settingsStore = accountStore,
                yaniAuthPreferences = authPrefs,
                applicationTokens = clientSettings.state.map { it.applicationToken },
                initialApplicationToken = clientSettings.state.value.applicationToken,
                fallbackApplicationToken = { clientSettings.state.value.applicationToken },
                fallbackLanguage = { clientSettings.state.value.language },
                scope = scope,
                engine = engine,
            )

            val okResponse = client.get("https://api.yani.tv/anime")
            assertEquals(HttpStatusCode.OK, okResponse.status)
            assertEquals(2, attempts.get())
            assertEquals("Bearer secret-refresh", capturedAuth)
            assertEquals("app-token-123", capturedApp)
            assertEquals(YaniContentLanguage.UKRAINIAN.apiCode, capturedLang)

            assertFailsWith<ResponseException> {
                client.get("https://api.yani.tv/unauthorized")
            }
            assertFailsWith<ResponseException> { client.post("https://api.yani.tv/mutation") }
            assertEquals(1, writes.get())
            client.get("https://api.yani.tv/profile") { header(HttpHeaders.Authorization, "Bearer explicit") }
            assertEquals("Bearer explicit", capturedAuth)
            authPrefs.setRefreshToken("changed")
            accountStore.setYaniContentLanguage(YaniContentLanguage.ENGLISH)
            client.get("https://api.yani.tv/profile")
            assertEquals("Bearer changed", capturedAuth)
            assertEquals("en", capturedLang)
            authPrefs.clearRefreshToken()
            client.get("https://api.yani.tv/profile")
            assertEquals(null, capturedAuth)
            client.get("https://example.org/anime")
            assertEquals(null, capturedApp)
            assertEquals(null, capturedAuth)
            assertEquals(null, capturedLang)
            client.close()
        } finally {
            scope.cancel()
            koinApp.close()
            dir.toFile().deleteRecursively()
        }
    }
}
