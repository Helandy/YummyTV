package su.afk.yummy.tv.source.aniboom.data.repository

import kotlinx.io.IOException
import su.afk.yummy.tv.core.common.player.PlayerStreamResolveStatus
import su.afk.yummy.tv.core.common.player.reportResolveStep
import su.afk.yummy.tv.source.aniboom.data.network.AniboomApi
import su.afk.yummy.tv.source.aniboom.data.utils.ANIBOOM_REFERER
import su.afk.yummy.tv.source.aniboom.data.utils.AniboomMediaLink
import su.afk.yummy.tv.source.aniboom.data.utils.aniboomEmbedUrl
import su.afk.yummy.tv.source.aniboom.data.utils.aniboomQualities
import su.afk.yummy.tv.source.aniboom.data.utils.diagnoseAniboomMissingMedia
import su.afk.yummy.tv.source.aniboom.data.utils.parseAniboomEmbedMedia
import su.afk.yummy.tv.source.aniboom.data.utils.parseAniboomSourceEndpoint
import su.afk.yummy.tv.source.aniboom.data.utils.parseAniboomSourcesJson
import su.afk.yummy.tv.source.aniboom.domain.model.AniboomStreams
import su.afk.yummy.tv.source.aniboom.domain.model.AniboomTarget
import su.afk.yummy.tv.source.aniboom.domain.repository.AniboomRepository
import kotlin.coroutines.cancellation.CancellationException

internal class AniboomRepositoryImpl(private val api: AniboomApi) : AniboomRepository {

    override suspend fun getStreams(target: AniboomTarget): AniboomStreams? {
        val embedUrl = aniboomEmbedUrl(target.aniboomId, target.episode, target.translation)
        val html = api.getEmbed(embedUrl, ANIBOOM_REFERER) ?: return null
        reportResolveStep(PlayerStreamResolveStatus.ExtractingLink)
        val media = resolveMedia(html, embedUrl) ?: return null
        if (!media.isHls) {
            return AniboomStreams(media.url, emptyMap())
        }
        reportResolveStep(PlayerStreamResolveStatus.LoadingPlaylist)
        // Без списка качеств плеер оставляет одно «Авто», поэтому сбой плейлиста не фатален.
        val qualities = try {
            aniboomQualities(api.getPlaylist(media.url), media.url)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyMap()
        }
        return AniboomStreams(media.url, qualities)
    }

    private suspend fun resolveMedia(
        html: String,
        embedUrl: String,
    ): AniboomMediaLink? = parseAniboomEmbedMedia(html) ?: run {
        val sourceEndpoint = parseAniboomSourceEndpoint(html) ?: run {
            reportResolveStep(PlayerStreamResolveStatus.LinkNotFound)
            throw IOException("Aniboom embed: нет ссылки (${diagnoseAniboomMissingMedia(html)})")
        }
        val sourcesJson = api.postSources(sourceEndpoint, embedUrl) ?: return null
        parseAniboomSourcesJson(sourcesJson) ?: run {
            reportResolveStep(PlayerStreamResolveStatus.LinkNotFound)
            throw IOException("Aniboom sources: нет ссылки на поток")
        }
    }
}
