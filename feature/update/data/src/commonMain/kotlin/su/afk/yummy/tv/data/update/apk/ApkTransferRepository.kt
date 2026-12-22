package su.afk.yummy.tv.data.update.apk

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeoutConfig
import io.ktor.client.plugins.onDownload
import io.ktor.client.plugins.timeout
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpHeaders
import io.ktor.http.contentLength
import io.ktor.http.isSuccess
import io.ktor.utils.io.ByteReadChannel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.io.IOException
import su.afk.yummy.tv.domain.update.repository.ApkDownloadRepository
import su.afk.yummy.tv.domain.update.repository.ApkInstallRepository

internal class ApkTransferRepository(
    private val httpClient: HttpClient,
    private val prepare: () -> Unit,
    private val write: suspend (ByteReadChannel) -> Long,
    private val finish: () -> String,
    private val cleanup: () -> Unit,
    private val httpError: (Int) -> String,
    private val incomplete: (Long, Long) -> String,
    private val installer: suspend (String) -> Unit,
) : ApkDownloadRepository, ApkInstallRepository {
    override suspend fun install(apkPath: String) = installer(apkPath)

    override suspend fun download(url: String, onProgress: suspend (Float) -> Unit): String =
        withContext(Dispatchers.IO) {
            prepare()
            try {
                // prepareGet стримит тело: обычный get() целиком буферизовал бы APK в памяти.
                httpClient.prepareGet(url) {
                    timeout {
                        // Общий клиент ограничивает весь запрос 20 с, а длительность скачивания APK
                        // зависит от сети — ограничиваем только простой сокета, а не всю загрузку.
                        requestTimeoutMillis = HttpTimeoutConfig.INFINITE_TIMEOUT_MS
                        socketTimeoutMillis = DOWNLOAD_SOCKET_TIMEOUT_MS
                    }
                    onDownload { bytesSentTotal, contentLength ->
                        if (contentLength != null && contentLength > 0) {
                            onProgress((bytesSentTotal.toFloat() / contentLength).coerceIn(0f, 1f))
                        }
                    }
                }.execute { response ->
                    if (!response.status.isSuccess()) {
                        throw IOException(httpError(response.status.value))
                    }

                    val written = write(response.bodyAsChannel())

                    // Длина сжатого ответа не равна числу записанных байт, поэтому сверяем только без кодирования.
                    val expected = response.contentLength()
                    val isEncoded = response.headers[HttpHeaders.ContentEncoding] != null
                    if (!isEncoded && expected != null && expected > 0 && written != expected) {
                        throw IOException(
                            incomplete(written, expected),
                        )
                    }
                }

                finish()
            } finally {
                cleanup()
            }
        }

    private companion object {
        const val DOWNLOAD_SOCKET_TIMEOUT_MS = 30_000L
    }
}
