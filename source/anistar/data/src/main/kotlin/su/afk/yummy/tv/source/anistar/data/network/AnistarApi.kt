package su.afk.yummy.tv.source.anistar.data.network

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import su.afk.yummy.tv.core.network.di.UnauthenticatedJsonClient
import su.afk.yummy.tv.core.network.yummy.StaticMirrorAvailabilitySource
import su.afk.yummy.tv.source.anistar.data.dto.AnistarMirrorResponseDto
import java.io.IOException
import javax.inject.Inject

/** Зеркало AniStar из статического S3/CDN-зеркала (`availability/mirrors.json`) и плеер-страница AniStar (потоки серии). */
internal class AnistarApi @Inject constructor(
    @param:UnauthenticatedJsonClient private val client: HttpClient,
    private val staticMirrorAvailabilitySources: Set<@JvmSuppressWildcards StaticMirrorAvailabilitySource> = emptySet(),
) {
    suspend fun getMirror(): AnistarMirrorResponseDto {
        val staticMirror = staticMirrorAvailabilitySources.firstOrNull()
            ?: throw IOException("AniStar mirror: статическое зеркало не подключено")
        val mirror = staticMirror.fetchMirrors()["anistar"]?.firstOrNull()
            ?: throw IOException("AniStar mirror: актуальный домен не найден в mirrors.json")
        return AnistarMirrorResponseDto(mirror = mirror)
    }

    /** HTML плеер-страницы тайтла с JS-массивом серий и ссылками на потоки; для несуществующей новости сайт отвечает 200 без серий. */
    suspend fun getPlayerPage(mirror: String, newsId: Long): String {
        val response = client.get("$mirror/test/player2/videoas_p2p_new.php") { url.parameters.append("id", newsId.toString()) }
        if (!response.status.isSuccess()) throw IOException("AniStar player: HTTP ${response.status.value}")
        return response.bodyAsText()
    }
}
