package su.afk.yummy.tv.source.ashdi.data.network

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.io.IOException

/** Страницы плеера Ashdi и его HLS-плейлисты. Заголовков не нужно: плеер и CDN отвечают без Referer. */
internal class AshdiApi(
    private val client: HttpClient,
) {
    /** Текст ответа; `null` при 404. */
    suspend fun getText(url: String): String? {
        val response = client.get(url)
        if (response.status == HttpStatusCode.NotFound) return null
        if (!response.status.isSuccess()) throw IOException("Ashdi: HTTP ${response.status.value}")
        return response.bodyAsText()
    }
}
