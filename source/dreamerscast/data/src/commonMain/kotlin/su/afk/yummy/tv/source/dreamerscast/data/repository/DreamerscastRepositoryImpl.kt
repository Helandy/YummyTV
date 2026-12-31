package su.afk.yummy.tv.source.dreamerscast.data.repository

import su.afk.yummy.tv.core.common.player.PlayerStreamResolveStatus
import su.afk.yummy.tv.core.common.player.reportResolveStep
import su.afk.yummy.tv.source.dreamerscast.data.network.DreamerscastApi
import su.afk.yummy.tv.source.dreamerscast.data.utils.dreamerscastHls
import su.afk.yummy.tv.source.dreamerscast.data.utils.dreamerscastPageUrl
import su.afk.yummy.tv.source.dreamerscast.data.utils.dreamerscastPlaylist
import su.afk.yummy.tv.source.dreamerscast.data.utils.dreamerscastQualities
import su.afk.yummy.tv.source.dreamerscast.domain.model.DreamerscastStreams
import su.afk.yummy.tv.source.dreamerscast.domain.model.DreamerscastTarget
import su.afk.yummy.tv.source.dreamerscast.domain.repository.DreamerscastRepository

internal class DreamerscastRepositoryImpl(private val api: DreamerscastApi) : DreamerscastRepository {

    /**
     * Цепочка: страница релиза → обфусцированный `new Playerjs("#2…")` → плейлист серий → HLS-мастер серии → варианты. Ссылки
     * CDN не подписаны и отвечают без заголовков.
     */
    override suspend fun getStreams(target: DreamerscastTarget): DreamerscastStreams? {
        val masterUrl = resolveMasterUrl(target) ?: return null
        reportResolveStep(PlayerStreamResolveStatus.LoadingPlaylist)
        val master = api.getText(masterUrl) ?: return null
        return DreamerscastStreams(qualities = dreamerscastQualities(master), masterUrl = masterUrl)
    }

    private suspend fun resolveMasterUrl(target: DreamerscastTarget): String? {
        val page = api.getText(dreamerscastPageUrl(target.slug)) ?: return null
        reportResolveStep(PlayerStreamResolveStatus.ExtractingLink)
        val playlist = dreamerscastPlaylist(page)
        if (playlist == null) {
            reportResolveStep(PlayerStreamResolveStatus.PlayerNotFound)
            return null
        }
        reportResolveStep(PlayerStreamResolveStatus.SearchingEpisode)
        return dreamerscastHls(playlist, target.episode).also {
            if (it == null) reportResolveStep(PlayerStreamResolveStatus.EpisodeNotFound)
        }
    }
}
