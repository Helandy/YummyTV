package su.afk.yummy.tv.source.collaps.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
import javax.inject.Inject

/**
 * Разрешает серию Collaps в отфильтрованный под выбранную озвучку поток:
 * приоритет DASH VP9 (до 1080p) → DASH AV1 (до 1080p при аппаратной поддержке) → HLS H.264 (до 720p).
 * Кэширует разобранный HTML-эмбед на 2 минуты, чтобы переключение серий/озвучек одного тайтла не делало лишний запрос.
 */
internal class CollapsRepositoryImpl @Inject constructor(
    private val api: CollapsApi,
    private val codecSupport: CollapsCodecSupport,
    private val userAgents: BrowserUserAgentProvider,
) : CollapsRepository {

    private val cacheLock = Mutex()
    private val embedCache = LinkedHashMap<String, CachedEmbed>()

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
        CollapsStreamsResult.Failed(e.message ?: e.javaClass.simpleName)
    }

    private suspend fun resolveQualities(
        episode: CollapsParsedEpisode,
        audioIndex: Int,
        userAgent: String,
    ): LinkedHashMap<String, String> {
        // 1. DASH VP9 (до 1080p)
        if (!episode.dash.isNullOrBlank() && codecSupport.supportsVp9()) {
            runCatching {
                val mpd = api.getManifest(episode.dash, userAgent)
                CollapsManifestUtils.buildDashQualities(mpd, audioIndex)
            }.getOrNull()?.takeIf { it.isNotEmpty() }?.let { return it }
        }

        // 2. DASH AV1 (до 1080p) — только при аппаратном декодере AV1
        if (!episode.dasha.isNullOrBlank() && codecSupport.supportsHardwareAv1()) {
            runCatching {
                val mpd = api.getManifest(episode.dasha, userAgent)
                CollapsManifestUtils.buildDashQualities(mpd, audioIndex)
            }.getOrNull()?.takeIf { it.isNotEmpty() }?.let { return it }
        }

        // 3. HLS H.264 (до 720p) — универсальный фолбэк
        if (!episode.hls.isNullOrBlank()) {
            runCatching {
                val m3u8 = api.getManifest(episode.hls, userAgent)
                CollapsManifestUtils.buildHlsQualities(m3u8, audioIndex)
            }.getOrNull()?.takeIf { it.isNotEmpty() }?.let { return it }
        }

        return LinkedHashMap()
    }

    private suspend fun loadEpisodes(kind: String, externalId: String, userAgent: String): List<CollapsParsedEpisode>? {
        val key = "$kind:$externalId:$userAgent"
        val now = System.currentTimeMillis()
        cacheLock.withLock {
            val cached = embedCache[key]
            if (cached != null && now - cached.fetchedAtMs < EMBED_CACHE_TTL_MS) {
                return cached.episodes
            }
        }

        val embedHost = api.resolveEmbedHost()
        val html = api.getEmbed(embedHost, kind, externalId, userAgent) ?: return null
        val episodes = CollapsEmbedUtils.parseEpisodes(html)
        if (episodes.isEmpty()) return null

        cacheLock.withLock {
            embedCache[key] = CachedEmbed(episodes, System.currentTimeMillis())
            if (embedCache.size > MAX_CACHED_EMBEDS) {
                val oldestKey = embedCache.keys.firstOrNull()
                if (oldestKey != null) embedCache.remove(oldestKey)
            }
        }
        return episodes
    }

    private data class CachedEmbed(
        val episodes: List<CollapsParsedEpisode>,
        val fetchedAtMs: Long,
    )

    private companion object {
        const val EMBED_CACHE_TTL_MS = 2 * 60 * 1000L
        const val MAX_CACHED_EMBEDS = 16
    }
}
