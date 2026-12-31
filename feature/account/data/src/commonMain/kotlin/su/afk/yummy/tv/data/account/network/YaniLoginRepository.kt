package su.afk.yummy.tv.data.account.network

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import su.afk.yummy.tv.data.account.dto.auth.YaniLoginBodyDto
import su.afk.yummy.tv.data.account.dto.auth.YaniLoginResponseDto
import su.afk.yummy.tv.data.account.dto.common.YaniErrorResponseDto

class YaniCaptchaRequiredException : RuntimeException("Captcha required")
class YaniAccountException(
    message: String,
    val code: Int? = null,
    val httpStatus: Int? = null,
) : RuntimeException(message)

internal const val CAPTCHA_ERROR_CODE = 420

internal fun YaniErrorResponseDto.isCaptchaRequired(status: HttpStatusCode): Boolean =
    status.value == CAPTCHA_ERROR_CODE || errorCode == CAPTCHA_ERROR_CODE ||
        error.contains("капч", ignoreCase = true) || error.contains("captcha", ignoreCase = true)

/** Общий запрос входа, включая проверку CAPTCHA по статусу и телу ответа. */
internal class YaniLoginRepository(
    private val client: HttpClient,
    private val json: Json,
    private val profileUrl: String,
) {
    suspend fun login(
        login: String,
        password: String,
        captchaResponse: String? = null,
        onStatus: (Int) -> Unit = {},
    ): String {
        val response = try {
            client.post("$profileUrl/login") {
                expectSuccess = false
                contentType(ContentType.Application.Json)
                setBody(json.encodeToString(YaniLoginBodyDto(login, password, captchaResponse)))
            }
        } catch (e: ClientRequestException) {
            onStatus(e.response.status.value)
            if (e.response.status.value == CAPTCHA_ERROR_CODE) throw YaniCaptchaRequiredException()
            throw e
        }
        onStatus(response.status.value)
        val raw = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throwLoginFailure(response.status, raw)
        }
        return json.decodeFromString<YaniLoginResponseDto>(raw).response.token
    }

    private fun throwLoginFailure(
        status: HttpStatusCode,
        raw: String,
    ): Nothing {
        val failure = try {
            json.decodeFromString<YaniErrorResponseDto>(raw)
        } catch (_: SerializationException) {
            YaniErrorResponseDto(error = status.description)
        }
        if (failure.isCaptchaRequired(status)) throw YaniCaptchaRequiredException()
        throw YaniAccountException(
            failure.error.ifBlank { failure.errorTitle.ifBlank { "Could not sign in" } },
            failure.errorCode,
        )
    }
}

/** Проверяет профиль до изменения активного аккаунта и записи токена. */
internal suspend fun <T, R> verifiedSignIn(
    token: String,
    fetch: suspend (String) -> T,
    userId: (T) -> Int,
    save: suspend (T, String) -> R,
): R {
    require(token.isNotBlank() && token.none { it.isISOControl() })
    val profile = fetch(token)
    require(userId(profile) > 0)
    return save(profile, token)
}
