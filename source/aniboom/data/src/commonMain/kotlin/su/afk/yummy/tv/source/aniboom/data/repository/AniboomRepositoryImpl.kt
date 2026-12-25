package su.afk.yummy.tv.source.aniboom.data.repository

import su.afk.yummy.tv.core.common.player.PlayerStreamResolveStatus
import su.afk.yummy.tv.core.common.player.reportResolveStep
import su.afk.yummy.tv.source.aniboom.data.network.AniboomApi
import su.afk.yummy.tv.source.aniboom.data.utils.ANIBOOM_REFERER
import su.afk.yummy.tv.source.aniboom.data.utils.aniboomEmbedUrl
import su.afk.yummy.tv.source.aniboom.data.utils.aniboomQualities
import su.afk.yummy.tv.source.aniboom.data.utils.parseAniboomHlsUrl
import su.afk.yummy.tv.source.aniboom.domain.model.AniboomStreams
import su.afk.yummy.tv.source.aniboom.domain.model.AniboomTarget
import su.afk.yummy.tv.source.aniboom.domain.repository.AniboomRepository
import kotlinx.io.IOException
import kotlin.coroutines.cancellation.CancellationException

internal class AniboomRepositoryImpl(
    private val api: AniboomApi,
) : AniboomRepository {

    override suspend fun getStreams(target: AniboomTarget): AniboomStreams? {
        val html = api.getEmbed(aniboomEmbedUrl(target.aniboomId, target.episode, target.translation), ANIBOOM_REFERER)
            ?: return null
        reportResolveStep(PlayerStreamResolveStatus.ExtractingLink)
        val hls = parseAniboomHlsUrl(html) ?: run {
            reportResolveStep(PlayerStreamResolveStatus.LinkNotFound)
            throw IOException("Aniboom embed: нет ссылки на HLS")
        }
        reportResolveStep(PlayerStreamResolveStatus.LoadingPlaylist)
        // Без списка качеств плеер оставляет одно «Авто», поэтому сбой плейлиста не фатален.
        val qualities = try {
            aniboomQualities(api.getPlaylist(hls), hls)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyMap()
        }
        return AniboomStreams(hls, qualities)
    }
}
