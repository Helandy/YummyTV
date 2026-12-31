package su.afk.yummy.tv.source.collaps.data.repository

import kotlinx.coroutines.CancellationException
import su.afk.yummy.tv.core.utils.network.BrowserUserAgentProvider
import su.afk.yummy.tv.source.collaps.data.network.CollapsApi
import su.afk.yummy.tv.source.collaps.data.utils.CollapsCodecSupport
import su.afk.yummy.tv.source.collaps.data.utils.CollapsEmbedUtils
import su.afk.yummy.tv.source.collaps.data.utils.CollapsManifestUtils
import su.afk.yummy.tv.source.collaps.data.utils.CollapsParsedEpisode
import su.afk.yummy.tv.source.collaps.domain.model.CollapsStreams
import su.afk.yummy.tv.source.collaps.domain.model.CollapsStreamsResult
import su.afk.yummy.tv.source.collaps.domain.model.CollapsTarget
import su.afk.yummy.tv.source.collaps.domain.repository.CollapsRepository

/**
 * Разрешает серию Collaps в отфильтрованный под выбранную озвучку поток:
 * приоритет DASH VP9 (до 1080p) → DASH AV1 (до 1080p при аппаратной поддержке) → HLS H.264 (до 720p).
 * Получает свежие ссылки при каждом запуске, включая восстановление после сбоя CDN.
 */
internal class CollapsRepositoryImpl(
    private val api: CollapsApi,
    private val codecSupport: CollapsCodecSupport,
    private val userAgents: BrowserUserAgentProvider,
) : CollapsRepository {

    override suspend fun resolveStreams(target: CollapsTarget): CollapsStreamsResult = try {
        val userAgent = userAgents.userAgent
        val headers = CollapsApi.streamHeaders(userAgent)
        val episodes = loadEpisodes(target.kind, target.externalId, userAgent)
            ?: return CollapsStreamsResult.NotFound

        val episode = episodes.firstOrNull {
            it.season == target.season && it.episode.equals(target.episode, ignoreCase = true)
        } ?: return CollapsStreamsResult.NotFound

        val audioIndex = CollapsEmbedUtils.resolveAudioIndex(episode.audioNames, target.dubbing)
        val qualities = resolveQualities(episode, audioIndex, userAgent)
        if (qualities.isEmpty()) {
            // Фолбэк на прямой URL, если манифест не удалось разобрать по высотам.
            val fallbackUrl = episode.hls ?: episode.dash ?: episode.dasha
                ?: return CollapsStreamsResult.NotFound
            CollapsStreamsResult.Success(
                CollapsStreams(
                    url = fallbackUrl,
                    headers = headers,
                    qualities = LinkedHashMap(),
                    subtitles = episode.subtitles,
                ),
            )
        } else {
            CollapsStreamsResult.Success(
                CollapsStreams(
                    url = qualities.values.last(),
                    headers = headers,
                    qualities = qualities,
                    subtitles = episode.subtitles,
                ),
            )
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        CollapsStreamsResult.Failed(e.message ?: e::class.simpleName ?: "Unknown error")
    }

    private suspend fun resolveQualities(
        episode: CollapsParsedEpisode,
        audioIndex: Int,
        userAgent: String,
    ): LinkedHashMap<String, String> = // 1. DASH VP9 (до 1080p)
        tryManifestQualities(
            url = episode.dash?.takeIf { it.isNotBlank() && episode.hls == null && codecSupport.supportsVp9() },
            userAgent = userAgent,
        ) { mpd -> CollapsManifestUtils.buildDashQualities(mpd, audioIndex) }
            // 2. DASH AV1 (до 1080p) — только при аппаратном декодере AV1
            ?: tryManifestQualities(
                url = episode.dasha?.takeIf { it.isNotBlank() && episode.hls == null && codecSupport.supportsAv1() },
                userAgent = userAgent,
            ) { mpd -> CollapsManifestUtils.buildDashQualities(mpd, audioIndex) }
            // 3. HLS H.264 (до 720p) — универсальный фолбэк
            ?: tryManifestQualities(
                url = episode.hls,
                userAgent = userAgent,
            ) { m3u8 -> CollapsManifestUtils.buildHlsQualities(m3u8, audioIndex) }
            ?: LinkedHashMap()

    private suspend fun tryManifestQualities(
        url: String?,
        userAgent: String,
        parse: (String) -> LinkedHashMap<String, String>,
    ): LinkedHashMap<String, String>? {
        val manifestUrl = url?.takeIf { it.isNotBlank() } ?: return null
        return runCatching { parse(api.getManifest(manifestUrl, userAgent)) }
            .getOrNull()
            ?.takeIf { it.isNotEmpty() }
    }

    private suspend fun loadEpisodes(
        kind: String,
        externalId: String,
        userAgent: String,
    ): List<CollapsParsedEpisode>? {
        val embedHost = api.resolveEmbedHost()
        val html = api.getEmbed(embedHost, kind, externalId, userAgent) ?: return null
        return CollapsEmbedUtils.parseEpisodes(html).takeIf { it.isNotEmpty() }
    }
}
