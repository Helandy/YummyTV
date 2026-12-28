package su.afk.yummy.tv.feature.details.episodes.handler

import su.afk.yummy.tv.core.model.mutation.PendingMutationQueue
import su.afk.yummy.tv.domain.account.usecase.RemoveWatchedVideosUseCase
import su.afk.yummy.tv.domain.account.usecase.SaveVideoWatchProgressUseCase
import su.afk.yummy.tv.domain.account.usecase.SyncVideoWatchesUseCase
import su.afk.yummy.tv.domain.player.usecase.ClearEpisodeWatchProgressUseCase
import su.afk.yummy.tv.domain.player.usecase.MarkEpisodeWatchedLocallyUseCase

internal fun createEpisodeWatchedHandler(
    markEpisodeWatchedLocally: MarkEpisodeWatchedLocallyUseCase,
    clearEpisodeWatchProgress: ClearEpisodeWatchProgressUseCase,
    saveVideoWatchProgress: SaveVideoWatchProgressUseCase,
    syncVideoWatches: SyncVideoWatchesUseCase,
    removeWatchedVideos: RemoveWatchedVideosUseCase,
    pendingMutationQueue: PendingMutationQueue,
): EpisodeWatchedHandler = EpisodeWatchedHandler(
    markEpisodeWatchedLocally = { animeId, episode, video, duration, meta ->
        markEpisodeWatchedLocally(
            animeId = animeId,
            episode = episode,
            videoId = video.id,
            episodeUrl = video.iframeUrl,
            durationMs = duration,
            animeTitle = meta.animeTitle,
            posterUrl = meta.posterUrl,
            playerName = video.player,
            dubbing = video.dubbing,
            screenshotUrl = meta.screenshotUrl,
        )
    },
    clearEpisodeWatchProgress = clearEpisodeWatchProgress::invoke,
    saveVideoWatchProgress = saveVideoWatchProgress,
    syncVideoWatches = syncVideoWatches,
    removeWatchedVideos = removeWatchedVideos,
    pendingMutationQueue = pendingMutationQueue,
)
