package su.afk.yummy.tv.source.collaps.data.network

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import su.afk.yummy.tv.core.network.di.UnauthenticatedJsonClient
import su.afk.yummy.tv.core.network.yummy.StaticMirrorAvailabilitySource
import java.io.IOException
import javax.inject.Inject

/**
 * Сетевой клиент Collaps: забирает актуальный embed-домен из `availability/mirrors.json` (с фолбэком
 * на `https://api.luxembd.ws`), читает HTML-эмбед и манифесты DASH/HLS с заголовком `Origin`.
 */
internal class CollapsApi @Inject constructor(
    @param:UnauthenticatedJsonClient private val client: HttpClient,
    private val staticMirrorAvailabilitySources: Set<@JvmSuppressWildcards StaticMirrorAvailabilitySource> = emptySet(),
) {
    suspend fun resolveEmbedHost(): String {
        val fromMirror = runCatching {
            staticMirrorAvailabilitySources.firstOrNull()?.fetchMirrors()?.get("collaps")?.firstOrNull()
        }.getOrNull()?.trim()?.trimEnd('/')
        return fromMirror?.takeIf { it.startsWith("http") } ?: DEFAULT_EMBED_HOST
    }

    /** HTML страницы эмбеда; `null` при 404. */
    suspend fun getEmbed(embedHost: String, kind: String, externalId: String): String? {
        val url = "${embedHost.trimEnd('/')}/embed/$kind/$externalId"
        val response = client.get(url) {
            header(HttpHeaders.UserAgent, DEFAULT_USER_AGENT)
            header("Origin", DEFAULT_ORIGIN)
            header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
        }
        if (response.status == HttpStatusCode.NotFound) return null
        if (!response.status.isSuccess()) throw IOException("Collaps embed: HTTP ${response.status.value}")
        return response.bodyAsText()
    }

    /** Манифест DASH (`.mpd`) или HLS (`master.m3u8`). */
    suspend fun getManifest(url: String): String {
        val response = client.get(url) {
            header(HttpHeaders.UserAgent, DEFAULT_USER_AGENT)
            header("Origin", DEFAULT_ORIGIN)
            header("Accept", "*/*")
        }
        if (!response.status.isSuccess()) throw IOException("Collaps manifest: HTTP ${response.status.value}")
        return response.bodyAsText()
    }

    companion object {
        const val DEFAULT_EMBED_HOST = "https://api.luxembd.ws"
        const val DEFAULT_ORIGIN = "https://kinokrad.my"

        /**
         * Collaps привязывает подпись `hu=` в CDN-ссылках к User-Agent запроса `/embed/...`.
         * Поэтому один и тот же UA передаётся в Ktor (эмбед + манифест) и в ExoPlayer (сегменты + субтитры).
         */
        const val DEFAULT_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

        val STREAM_HEADERS: Map<String, String> = mapOf(
            "User-Agent" to DEFAULT_USER_AGENT,
            "Origin" to DEFAULT_ORIGIN,
            "Accept" to "*/*",
        )
    }
}
