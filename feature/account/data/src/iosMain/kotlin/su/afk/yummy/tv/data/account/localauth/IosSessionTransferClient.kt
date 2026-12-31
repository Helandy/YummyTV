package su.afk.yummy.tv.data.account.localauth

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.data.account.dto.auth.SessionTransferDto
import su.afk.yummy.tv.data.account.dto.auth.SessionTransferErrorDto
import su.afk.yummy.tv.data.account.utils.IosLocalAuthCrypto
import su.afk.yummy.tv.domain.account.model.DiscoveredDevice
import su.afk.yummy.tv.domain.account.model.LocalAuthError
import su.afk.yummy.tv.domain.account.model.SessionTransferException

/** Отправка зашифрованной сессии с iOS на выбранное устройство в локальной сети. */
internal class IosSessionTransferClient(private val httpClient: HttpClient) {
    suspend fun transfer(
        device: DiscoveredDevice,
        pin: String,
        refreshToken: String,
    ) {
        withContext(Dispatchers.IO) {
            val payload = IosLocalAuthCrypto.encrypt(refreshToken, pin)
            val url = "http://${device.host}:${device.port}${IosLocalAuthContract.TRANSFER_PATH}"
            val response = httpClient.post(url) {
                contentType(ContentType.Application.Json)
                setBody(SessionTransferDto(payload.data, payload.iv, payload.salt))
            }
            if (!response.status.isSuccess()) {
                throw SessionTransferException(
                    message = "Session transfer failed: ${response.status}",
                    reason = response.failureReason(),
                )
            }
        }
    }

    private suspend fun HttpResponse.failureReason(): LocalAuthError? =
        runSuspendCatching { LocalAuthError.valueOf(body<SessionTransferErrorDto>().error) }.getOrNull()
}
