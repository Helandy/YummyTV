package su.afk.yummy.tv.domain.player.utils

import su.afk.yummy.tv.core.common.player.balancerDisplayComparator
import su.afk.yummy.tv.core.common.player.isKodikPlayerUrl
import su.afk.yummy.tv.core.common.player.isSupportedPlayerUrl
import su.afk.yummy.tv.domain.player.model.PlayerSourceBalancer
import su.afk.yummy.tv.domain.player.model.PlayerSourceDubbing
import su.afk.yummy.tv.domain.player.model.PlayerSourceEpisode
import su.afk.yummy.tv.domain.player.model.PlayerSourceGraph
import su.afk.yummy.tv.domain.player.model.PlayerSourceRequest
import su.afk.yummy.tv.domain.player.model.PlayerSourceSelection
import su.afk.yummy.tv.domain.player.model.PlayerSourceVideo

internal fun PlayerSourceRequest.toFallbackVideo(): PlayerSourceVideo = PlayerSourceVideo(
    id = selectedVideoId,
    episode = episode,
    dubbing = dubbing,
    player = playerName,
    playerId = selectedPlayerId,
    iframeUrl = iframeUrl,
)

internal fun List<PlayerSourceVideo>.selectRequestedVideo(request: PlayerSourceRequest): PlayerSourceVideo? =
    firstOrNull { request.selectedVideoId > 0 && it.id == request.selectedVideoId }
        ?: firstOrNull { request.iframeUrl.isNotBlank() && it.iframeUrl == request.iframeUrl }
        ?: firstOrNull {
            request.episode.isNotBlank() &&
                it.episode == request.episode &&
                it.player == request.playerName &&
                it.dubbing == request.dubbing
        }
        ?: firstOrNull { request.episode.isNotBlank() && it.episode == request.episode }

internal fun List<PlayerSourceVideo>.toPlayerSourceGraph(
    selectedVideo: PlayerSourceVideo,
    fallbackScreenshotUrl: String,
): PlayerSourceGraph {
    // Запрошенной серии может не быть в загруженном списке (источник не ответил, серию сняли):
    // без неё балансер выбранного плеера остался бы без озвучек и серий, а активная ссылка стала бы пустой.
    val videos = if (selectedVideo in this) this else this + selectedVideo
    val supportedBalancers = videos
        .map { it.player }
        .distinct()
        .filter { player ->
            videos.firstOrNull { it.player == player }?.iframeUrl?.isSupportedPlayerUrl() == true
        }
    val balancerNames = (listOf(selectedVideo.player) + supportedBalancers)
        .distinct()
        .sortedWith(
            balancerDisplayComparator(
                playerName = { it },
                iframeUrl = { balancerName ->
                    videos.firstOrNull { it.player == balancerName }?.iframeUrl.orEmpty()
                },
                views = { balancerName ->
                    videos.filter { it.player == balancerName }.sumOf { it.views ?: 0 }
                },
            ),
        )
    val kodikIframeByEpisode = videos
        .filter { it.iframeUrl.isKodikPlayerUrl() }
        .groupBy { it.episode }
        .mapValues { (_, group) -> group.first().iframeUrl }

    val balancers = balancerNames.map { balancerName ->
        buildSourceBalancer(
            balancerName = balancerName,
            balancerVideos = videos.filter { it.player == balancerName },
            selectedVideo = selectedVideo,
            kodikIframeByEpisode = kodikIframeByEpisode,
            fallbackScreenshotUrl = fallbackScreenshotUrl,
        )
    }

    val balancerIndex =
        balancers.indexOfFirst { it.name == selectedVideo.player }.coerceAtLeast(0)
    val selectedBalancer = balancers.getOrNull(balancerIndex)
    val dubbingIndex = selectedBalancer
        ?.dubbings
        ?.indexOfFirst { it.name == selectedVideo.dubbing }
        ?.coerceAtLeast(0)
        ?: 0
    val selectedDubbing = selectedBalancer?.dubbings?.getOrNull(dubbingIndex)
    val episodeIndex = selectedDubbing
        ?.episodes
        ?.indexOfFirst { episode ->
            episode.id == selectedVideo.id ||
                (episode.number == selectedVideo.episode && episode.iframeUrl == selectedVideo.iframeUrl)
        }
        ?.coerceAtLeast(0)
        ?: 0

    return PlayerSourceGraph(
        balancers = balancers,
        selection = PlayerSourceSelection(
            balancerIndex = balancerIndex,
            dubbingIndex = dubbingIndex,
            episodeIndex = episodeIndex,
        ),
    )
}

private fun buildSourceBalancer(
    balancerName: String,
    balancerVideos: List<PlayerSourceVideo>,
    selectedVideo: PlayerSourceVideo,
    kodikIframeByEpisode: Map<String, String>,
    fallbackScreenshotUrl: String,
): PlayerSourceBalancer {
    val dubbingNames = balancerVideos.map { it.dubbing }.distinct()
    return PlayerSourceBalancer(
        name = balancerName,
        dubbings = dubbingNames.map { dubbingName ->
            val dubbingVideos = balancerVideos.filter { it.dubbing == dubbingName }
            val episodes = dubbingVideos
                .sortedByEpisode()
                .dedupedByEpisode(selectedVideo)
                .map { source ->
                    PlayerSourceEpisode(
                        id = source.id,
                        playerId = source.playerId,
                        number = source.episode,
                        iframeUrl = source.iframeUrl,
                        screenshotUrl = kodikIframeByEpisode[source.episode]
                            ?: fallbackScreenshotUrl.takeIf { source.id == selectedVideo.id }
                            ?: "",
                        skips = source.skips,
                        watchedEndTimeSeconds = source.watchedEndTimeSeconds,
                        watchedDateSeconds = source.watchedDateSeconds,
                        durationSeconds = source.durationSeconds,
                    )
                }
            PlayerSourceDubbing(
                name = dubbingName,
                episodes = episodes,
                views = dubbingVideos.sumViews(),
            )
        },
    )
}

/**
 * Одна и та же серия у yani может прийти несколькими записями (например, `"02"` и `"2"`,
 * схлопнутые нормализацией) — оставляем по одной на номер, не теряя выбранную пользователем.
 */
internal fun List<PlayerSourceVideo>.dedupedByEpisode(selectedVideo: PlayerSourceVideo): List<PlayerSourceVideo> =
    groupBy { it.episode }
        .values
        .map { group ->
            group.firstOrNull { it.id == selectedVideo.id }
                ?: group.firstOrNull { it.iframeUrl == selectedVideo.iframeUrl }
                ?: group.maxByOrNull { it.views ?: 0 }
                ?: group.first()
        }

internal fun List<PlayerSourceVideo>.sortedByEpisode(): List<PlayerSourceVideo> = sortedBy {
    it.episode.toIntOrNull()
        ?: Int.MAX_VALUE
}

internal fun List<PlayerSourceVideo>.sumViews(): Int = sumOf { it.views ?: 0 }
