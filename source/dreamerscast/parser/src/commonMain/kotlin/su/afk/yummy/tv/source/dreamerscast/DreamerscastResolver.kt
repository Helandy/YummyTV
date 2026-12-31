package su.afk.yummy.tv.source.dreamerscast

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import su.afk.yummy.tv.source.dreamerscast.data.dto.AvailabilityDto
import su.afk.yummy.tv.source.dreamerscast.data.mapper.releasePage
import su.afk.yummy.tv.source.dreamerscast.data.mapper.toEpisodes
import su.afk.yummy.tv.source.dreamerscast.data.utils.dreamerscastHls
import su.afk.yummy.tv.source.dreamerscast.data.utils.dreamerscastPlaylist
import su.afk.yummy.tv.source.dreamerscast.domain.model.Episode

class DreamerscastResolver(
    private val client: HttpClient,
    private val mirrorBaseUrl: String = "",
    private val mirrorHeaderName: String = "",
    private val mirrorToken: String = "",
) {
    private val json = Json { ignoreUnknownKeys = true }

    // В индексе онгоингов лежат свежие серии, в шардах — завершённые релизы.
    suspend fun episodes(malId: Int): List<Episode> {
        if (malId <= 0 || !mirrorBaseUrl.startsWith("https://")) return emptyList()
        val shard = (malId % 100).toString().padStart(2, '0')
        val snapshot = availability("ongoing.json")?.get(malId.toString()) as? JsonObject
            ?: availability("$shard/$malId.json") ?: return emptyList()
        return json.decodeFromJsonElement<AvailabilityDto>(snapshot).toEpisodes()
    }

    private suspend fun availability(path: String): JsonObject? {
        val url = "${mirrorBaseUrl.trimEnd('/')}/availability/$path"
        val authenticated = mirrorHeaderName.isNotBlank() && mirrorToken.isNotBlank()
        // Не пересылаем пользовательский заголовок зеркала при перенаправлении.
        val mirror = if (authenticated) client.config { followRedirects = false } else client
        try {
            val response = mirror.get(url) {
                if (authenticated) header(mirrorHeaderName, mirrorToken)
            }
            if (!response.status.isSuccess()) return null
            return json.parseToJsonElement(response.bodyAsText()) as? JsonObject
        } finally {
            if (authenticated) mirror.close()
        }
    }

    // Возвращаем исходный HLS master, чтобы движок мог менять качество на лету.
    suspend fun resolve(
        pageUrl: String,
        episode: Int,
    ): String? {
        if (episode <= 0) return null
        val response = client.get(releasePage(pageUrl) ?: return null)
        if (!response.status.isSuccess()) return null
        val playlist = dreamerscastPlaylist(response.bodyAsText()) ?: return null
        return dreamerscastHls(playlist, episode)
    }
}
