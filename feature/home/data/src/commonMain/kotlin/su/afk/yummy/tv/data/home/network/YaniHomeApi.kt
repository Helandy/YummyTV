package su.afk.yummy.tv.data.home.network

import io.ktor.client.call.body
import io.ktor.client.request.get
import su.afk.yummy.tv.core.network.yani.YANI_BASE_URL
import io.ktor.client.HttpClient
import su.afk.yummy.tv.core.network.yani.YaniMirrorFallback
import su.afk.yummy.tv.data.home.dto.YaniFeedDto
import su.afk.yummy.tv.data.home.dto.YaniLastWatchesDto

class YaniHomeApi(
    private val clientProvider: suspend () -> HttpClient,
    private val fallback: YaniMirrorFallback,
) {
    suspend fun getFeed(): YaniFeedDto = fallback.call(
        primary = { clientProvider().get("$YANI_BASE_URL/feed").body() },
        mirror = { fallback.mirrorGetBody("/yani/feed") },
    )

    suspend fun getLastWatches(): YaniLastWatchesDto =
        clientProvider().get("$YANI_BASE_URL/video/last-watches").body()
}
