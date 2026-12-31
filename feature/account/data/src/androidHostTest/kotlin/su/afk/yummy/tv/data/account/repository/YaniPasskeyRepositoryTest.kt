package su.afk.yummy.tv.data.account.repository

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.common.coroutines.AppClock
import su.afk.yummy.tv.core.network.yani.YaniApiJson
import su.afk.yummy.tv.core.network.yani.YaniHttpClientProvider
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.data.account.network.YaniAccountApi
import su.afk.yummy.tv.data.account.utils.extractPasskeyAttestationKeyData
import su.afk.yummy.tv.domain.account.model.AccountCaptchaRequiredException
import su.afk.yummy.tv.domain.account.model.LoginException
import su.afk.yummy.tv.domain.account.model.PasskeyRegistrationException
import su.afk.yummy.tv.domain.account.model.YaniAccount
import su.afk.yummy.tv.domain.account.repository.AccountRepository

class YaniPasskeyRepositoryTest : BaseUnitTest() {

    private val accountRepository: AccountRepository = mockk()
    private val analyticsTracker: AnalyticsTracker = mockk(relaxed = true)
    private val appClock: AppClock = mockk(relaxed = true)
    private val jsonHeaders = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())

    private fun buildRepository(engine: MockEngine): YaniPasskeyRepository {
        val client = HttpClient(engine) {
            expectSuccess = true
            install(ContentNegotiation) { json(YaniApiJson) }
        }
        val provider = mockk<YaniHttpClientProvider> {
            coEvery { get() } returns client
        }
        val api = YaniAccountApi(provider::get, analyticsTracker, appClock)
        return YaniPasskeyRepository(api, accountRepository, ::extractPasskeyAttestationKeyData)
    }

    @Test
    fun `getCreationOptions and registerPasskey call gen and post endpoints`() = runTest {
        var capturedRegisterBody = ""
        val engine = MockEngine { request ->
            when {
                request.method == HttpMethod.Get && request.url.encodedPath == "/profile/passkeys/gen" -> respond(
                    content = """
                        {
                          "response": {
                            "challenge": "YWJjZA==",
                            "rp": { "id": "ru.yummyani.me", "name": "YummyAnime Auth" },
                            "user": { "id": "id42", "name": "sandy", "displayName": "Sandy" },
                            "pubKeyCredParams": [{ "type": "public-key", "alg": -7 }],
                            "excludeCredentials": [],
                            "timeout": 120000
                          }
                        }
                    """.trimIndent(),
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders,
                )

                request.method == HttpMethod.Post && request.url.encodedPath == "/profile/passkeys" -> {
                    capturedRegisterBody = request.body.toByteArray().decodeToString()
                    respond(
                        content = """{"response": null}""",
                        status = HttpStatusCode.OK,
                        headers = jsonHeaders,
                    )
                }

                request.method == HttpMethod.Get && request.url.encodedPath == "/profile/passkeys/challenge" -> respond(
                    content = """{"response": {"challenge": "eHl6", "id": 101}}""",
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders,
                )

                else -> error("Unexpected request: ${request.method} ${request.url}")
            }
        }
        val repo = buildRepository(engine)

        val options = repo.getCreationOptions()
        assertTrue(options.requestJson.contains("ru.yummyani.me"))

        // После gen репозиторий запоминает rp.id сервера для последующего входа
        val loginReq = repo.getLoginRequest()
        assertTrue(loginReq.requestJson.contains("ru.yummyani.me"))

        repo.registerPasskey(
            """
            {
              "id": "Y3JlZC0x",
              "authenticatorAttachment": "platform",
              "response": {
                "clientDataJSON": "Y2xpZW50",
                "attestationObject": "YXR0ZXN0",
                "authenticatorData": "YXV0aA",
                "publicKey": "cHVi",
                "publicKeyAlgorithm": -7
              }
            }
            """.trimIndent(),
        )

        val sentJson = Json.parseToJsonElement(capturedRegisterBody).jsonObject
        assertEquals("Y3JlZC0x", sentJson.getValue("id").jsonPrimitive.content)
        assertEquals("platform", sentJson.getValue("type").jsonPrimitive.content)
        assertEquals("cHVi", sentJson.getValue("response").jsonObject.getValue("public_key").jsonPrimitive.content)
    }

    @Test
    fun `loginWithPasskey exchanges assertion for token with need_json true and signs in`() = runTest {
        var capturedAuthBody = ""
        val expectedAccount = YaniAccount(id = 42, nickname = "sandy")
        coEvery { accountRepository.signInWithToken("jwt-passkey-token") } returns expectedAccount

        val engine = MockEngine { request ->
            when {
                request.method == HttpMethod.Get && request.url.encodedPath == "/profile/passkeys/challenge" -> respond(
                    content = """{"response": {"challenge": "Y2hhbGxlbmdl", "id": 888}}""",
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders,
                )

                request.method == HttpMethod.Post && request.url.encodedPath == "/profile/passkeys/auth" -> {
                    capturedAuthBody = request.body.toByteArray().decodeToString()
                    respond(
                        content = """{"response": {"success": true, "token": "jwt-passkey-token"}}""",
                        status = HttpStatusCode.OK,
                        headers = jsonHeaders,
                    )
                }

                else -> error("Unexpected request: ${request.method} ${request.url}")
            }
        }
        val repo = buildRepository(engine)

        val loginRequest = repo.getLoginRequest()
        assertEquals(888L, loginRequest.challengeId)

        val account = repo.loginWithPasskey(
            challengeId = loginRequest.challengeId,
            authenticationResponseJson = """
                {
                  "id": "Y3JlZC1hdXRo",
                  "response": {
                    "clientDataJSON": "Y2xpZW50",
                    "authenticatorData": "YXV0aA",
                    "signature": "c2lnbmF0dXJl",
                    "userHandle": "aWQ0Mg"
                  }
                }
            """.trimIndent(),
        )

        assertEquals(expectedAccount, account)
        coVerify(exactly = 1) { accountRepository.signInWithToken("jwt-passkey-token") }
        val sentJson = Json.parseToJsonElement(capturedAuthBody).jsonObject
        assertTrue(sentJson.getValue("need_json").jsonPrimitive.boolean)
        assertEquals(888L, sentJson.getValue("challenge_id").jsonPrimitive.long)
        assertEquals("Y3JlZC1hdXRo", sentJson.getValue("id").jsonPrimitive.content)
    }

    @Test
    fun `server errors map to PasskeyRegistrationException, LoginException, and AccountCaptchaRequiredException`() =
        runTest {
            var authStatus = HttpStatusCode.BadRequest
            var authBody = """{"error": "Ключ не найден", "error_code": 400}"""
            val engine = MockEngine { request ->
                when (request.url.encodedPath) {
                    "/profile/passkeys/gen" -> respond(
                        content = """{"error": "Сессия истекла", "error_code": 401}""",
                        status = HttpStatusCode.Unauthorized,
                        headers = jsonHeaders,
                    )

                    "/profile/passkeys/auth" -> respond(
                        content = authBody,
                        status = authStatus,
                        headers = jsonHeaders,
                    )

                    else -> error("Unexpected path: ${request.url.encodedPath}")
                }
            }
            val repo = buildRepository(engine)

            try {
                repo.getCreationOptions()
                fail("Expected PasskeyRegistrationException")
            } catch (e: PasskeyRegistrationException) {
                assertEquals("Сессия истекла", e.message)
            }

            val sampleAssertion = """
            {
              "id": "Y3JlZA",
              "response": {
                "clientDataJSON": "Y2xpZW50",
                "authenticatorData": "YXV0aA",
                "signature": "c2ln"
              }
            }
            """.trimIndent()

            try {
                repo.loginWithPasskey(1L, sampleAssertion)
                fail("Expected LoginException")
            } catch (e: LoginException) {
                assertEquals("Ключ не найден", e.message)
            }

            authStatus = HttpStatusCode(420, "Captcha")
            authBody = """{"error": "Пройдите капчу", "error_code": 420}"""
            try {
                repo.loginWithPasskey(1L, sampleAssertion)
                fail("Expected AccountCaptchaRequiredException")
            } catch (_: AccountCaptchaRequiredException) {
                // ожидаемо
            }
        }
}
