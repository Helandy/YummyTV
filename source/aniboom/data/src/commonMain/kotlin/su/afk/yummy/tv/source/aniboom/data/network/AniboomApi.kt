package su.afk.yummy.tv.source.aniboom.data.network

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.io.IOException

/** Эмбед AniBoom (поток серии). Наличие тайтла приходит из общей ручки наличия, см. `:source:availability`. */
internal class AniboomApi(private val client: HttpClient) {
    /** HTML страницы эмбеда; `null` при 404: серии или озвучки там нет. */
    suspend fun getEmbed(
        url: String,
        referer: String,
    ): String? {
        val response = client.get(url) { header("Referer", referer) }
        if (response.status == HttpStatusCode.NotFound) return null
        if (!response.status.isSuccess()) throw IOException("Aniboom embed: HTTP ${response.status.value}")
        return response.bodyAsText()
    }

    /** JSON со ссылками на потоки (`hls`/`dash`) по `sourceEndpoint` из `data-parameters`; `null` при 404. */
    suspend fun postSources(
        url: String,
        referer: String,
    ): String? {
        val response = client.post(url) {
            header("Referer", referer)
            header("Origin", ANIBOOM_ORIGIN)
            header("Accept", "application/json")
            contentType(ContentType.Application.Json)
            setBody("{}")
        }
        if (response.status == HttpStatusCode.NotFound) return null
        if (!response.status.isSuccess()) throw IOException("Aniboom sources: HTTP ${response.status.value}")
        return response.bodyAsText()
    }

    /** Мастер-плейлист HLS. Заголовков нет намеренно: CDN отвечает 400 на запрос с `Referer`/`Origin`. */
    suspend fun getPlaylist(url: String): String {
        val response = client.get(url)
        if (!response.status.isSuccess()) throw IOException("Aniboom playlist: HTTP ${response.status.value}")
        return response.bodyAsText()
    }

    private companion object {
        const val ANIBOOM_ORIGIN = "https://aniboom.one"
    }
}
