package su.afk.yummy.tv.source.fenix.data.repository

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.player.PlayerStreamResolveStatus
import su.afk.yummy.tv.core.common.player.reportResolveStep
import su.afk.yummy.tv.source.fenix.data.dto.FenixEpisodeDto
import su.afk.yummy.tv.source.fenix.data.dto.FenixPlaylistDto
import su.afk.yummy.tv.source.fenix.data.model.FenixPage
import su.afk.yummy.tv.source.fenix.data.network.FenixApi
import su.afk.yummy.tv.source.fenix.data.utils.fenixAccessToken
import su.afk.yummy.tv.source.fenix.data.utils.fenixEdgeAccess
import su.afk.yummy.tv.source.fenix.data.utils.fenixEpisode
import su.afk.yummy.tv.source.fenix.data.utils.fenixEpisodeDetail
import su.afk.yummy.tv.source.fenix.data.utils.fenixEpisodeDetailPath
import su.afk.yummy.tv.source.fenix.data.utils.fenixEpisodeMaster
import su.afk.yummy.tv.source.fenix.data.utils.fenixPlaylist
import su.afk.yummy.tv.source.fenix.data.utils.hasStreams
import su.afk.yummy.tv.source.fenix.data.utils.parseFenixPage
import su.afk.yummy.tv.source.fenix.data.utils.signedFenixEdgeMaster
import su.afk.yummy.tv.source.fenix.data.utils.signedFenixMaster
import su.afk.yummy.tv.source.fenix.domain.model.FenixStreams
import su.afk.yummy.tv.source.fenix.domain.model.FenixStreamsResult
import su.afk.yummy.tv.source.fenix.domain.repository.FenixRepository

internal class FenixRepositoryImpl(private val api: FenixApi) : FenixRepository {

    /**
     * Страница плеера → `FENIX_PLAYLIST` (серия; потоки и озвучки либо в ней, либо отдельным запросом `/api/playback/…`) и `FENIX_MEDIA_ACCESS` (токен) → HLS-мастер с токеном в query. Токен
     * живёт ограниченное время, поэтому страница читается при каждом воспроизведении. Гео-блока у Fenix нет. Основной
     * медиа-хост бывает недоступен или медленен: у страницы есть запасной хост (`edge`), и тот же мастер
     * проверяется на обоих хостах параллельно, см. [firstReachable].
     */
    override suspend fun getStreams(
        pageUrl: String,
        track: String?,
    ): FenixStreamsResult {
        val page = parseFenixPage(pageUrl)
        if (page == null) {
            reportResolveStep(PlayerStreamResolveStatus.PlayerNotFound)
            return FenixStreamsResult.NotFound
        }
        val html = api.getText("https://fenixplay.xyz${page.path}") ?: return FenixStreamsResult.NotFound
        val master = resolveSignedMaster(html, page, track) ?: return FenixStreamsResult.NotFound
        val edgeMaster = fenixEdgeAccess(html)?.let { signedFenixEdgeMaster(master, it) }
        val finalMaster = if (edgeMaster != null) firstReachable(master, edgeMaster) else master
        return FenixStreamsResult.Success(FenixStreams(masterUrl = finalMaster))
    }

    private suspend fun resolveSignedMaster(
        html: String,
        page: FenixPage,
        track: String?,
    ): String? {
        reportResolveStep(PlayerStreamResolveStatus.ExtractingLink)
        val playlist = fenixPlaylist(html)
        val token = if (playlist != null) fenixAccessToken(html) else null
        if (playlist == null || token == null) {
            reportResolveStep(
                if (playlist ==
                    null
                ) {
                    PlayerStreamResolveStatus.PlayerNotFound
                } else {
                    PlayerStreamResolveStatus.LinkNotFound
                },
            )
            return null
        }
        val episode = resolveEpisode(playlist, page) ?: return null
        reportResolveStep(PlayerStreamResolveStatus.ExtractingLink)
        return fenixEpisodeMaster(episode, page, track)
            ?.let { signedFenixMaster(it, token) }
            .also { if (it == null) reportResolveStep(PlayerStreamResolveStatus.LinkNotFound) }
    }

    private suspend fun resolveEpisode(
        playlist: FenixPlaylistDto,
        page: FenixPage,
    ): FenixEpisodeDto? {
        reportResolveStep(PlayerStreamResolveStatus.SearchingEpisode)
        val indexed = fenixEpisode(playlist, page)
        if (indexed == null) {
            reportResolveStep(PlayerStreamResolveStatus.EpisodeNotFound)
            return null
        }
        if (indexed.hasStreams()) return indexed
        reportResolveStep(PlayerStreamResolveStatus.LoadingPlaylist)
        val path = fenixEpisodeDetailPath(playlist.slug, indexed)
        val access = playlist.playback?.token?.takeIf { it.isNotBlank() }
        return if (path == null || access == null) {
            if (path == null) reportResolveStep(PlayerStreamResolveStatus.EpisodeNotFound)
            null
        } else {
            api.getPlayback(path, access)?.let(::fenixEpisodeDetail)
        }
    }

    /**
     * Основной хост может отвечать медленно (даже если мастер ещё проходит, плейлисты и сегменты потом встают), поэтому оба
     * адреса пробуются параллельно и играет тот, что ответил первым; основной выигрывает при равенстве. Если не ответил ни
     * один — основной, как раньше.
     */
    private suspend fun firstReachable(
        main: String,
        edge: String,
    ): String = coroutineScope {
        val results = Channel<String?>(Channel.UNLIMITED)
        val probes = listOf(main, edge).map { url ->
            launch { results.send(url.takeIf { api.isReachable(it, FIRST_BYTE_TIMEOUT_MS) }) }
        }
        var winner: String? = null
        repeat(probes.size) { if (winner == null) winner = results.receive() }
        probes.forEach { it.cancel() }
        winner ?: main
    }

    private companion object {
        const val FIRST_BYTE_TIMEOUT_MS = 4_000L
    }
}
