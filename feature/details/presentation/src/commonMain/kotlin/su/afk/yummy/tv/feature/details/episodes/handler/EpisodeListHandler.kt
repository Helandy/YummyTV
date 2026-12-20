package su.afk.yummy.tv.feature.details.episodes.handler

import kotlinx.collections.immutable.toImmutableList
import su.afk.yummy.tv.core.common.episode.episodeGroupKey
import su.afk.yummy.tv.domain.videodownload.model.DownloadTask
import su.afk.yummy.tv.domain.videodownload.model.DownloadStatus
import su.afk.yummy.tv.feature.details.episodes.EpisodesState
import kotlinx.coroutines.flow.Flow
import su.afk.yummy.tv.feature.details.episodes.utils.buildEpisodeGroups
import su.afk.yummy.tv.feature.details.model.DetailsWatchProgressIndex
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.core.model.anime.AnimeWatchProgress
import su.afk.yummy.tv.core.model.anime.isWatchedProgress
import su.afk.yummy.tv.core.preferences.settings.AppearanceSettingsStore
import su.afk.yummy.tv.domain.anime.usecase.GetAnimeEpisodeInfoUseCase
import su.afk.yummy.tv.domain.anime.usecase.ObserveAnimeEpisodeFlagsUseCase
import su.afk.yummy.tv.domain.watchlater.usecase.AddWatchLaterEpisodeUseCase
import su.afk.yummy.tv.domain.watchlater.usecase.ObserveWatchLaterEpisodesUseCase
import su.afk.yummy.tv.domain.watchlater.usecase.RemoveWatchLaterEpisodeUseCase

/** Инкапсулирует операции над сериями карточки тайтла без утечки UseCase в UI-модуль. */
class EpisodeListHandler internal constructor(
    private val handler: EpisodeWatchedHandler,
    private val flagsUseCase: ObserveAnimeEpisodeFlagsUseCase,
    private val appearanceStore: AppearanceSettingsStore,
    private val info: GetAnimeEpisodeInfoUseCase,
    private val observeLaterUseCase: ObserveWatchLaterEpisodesUseCase,
    private val addLaterUseCase: AddWatchLaterEpisodeUseCase,
    private val removeLaterUseCase: RemoveWatchLaterEpisodeUseCase,
) {
    val showEpisodeFlags: Flow<Boolean> get() = appearanceStore.showEpisodeFlags

    fun observeFlags(animeId: Int) = flagsUseCase(animeId)

    fun observeWatchLater(animeId: Int): Flow<Set<String>> = observeLaterUseCase(animeId)

    suspend fun addWatchLater(
        animeId: Int,
        episode: String,
        animeTitle: String,
        posterUrl: String,
        screenshotUrl: String,
    ) = addLaterUseCase(
        animeId = animeId,
        episode = episode,
        animeTitle = animeTitle,
        posterUrl = posterUrl,
        screenshotUrl = screenshotUrl,
    )

    suspend fun removeWatchLater(animeId: Int, episode: String) =
        removeLaterUseCase(animeId, episode)

    suspend fun episodeInfo(id: Int) = runSuspendCatching { info(id) }.getOrDefault(emptyMap())

    fun completedEpisodes(
        animeId: Int,
        tasks: List<DownloadTask>,
        videos: List<AnimeVideo>,
    ): Map<Pair<String, String>, EpisodesState.DownloadedEpisodeAction<String>> {
        val groups = videos.groupBy { it.episode.episodeGroupKey() }
        return tasks.filter { it.animeId == animeId && it.status == DownloadStatus.Done }.associate { task ->
            val key = task.episode.episodeGroupKey()
            val group = groups[key].orEmpty()
            (key to task.dubbing) to EpisodesState.DownloadedEpisodeAction(
                downloadId = task.id,
                episode = task.episode,
                downloadedDubbing = task.dubbing,
                playerName = "",
                qualityLabel = task.maxHeight?.let { "${it}p" }.orEmpty(),
                bytesDownloaded = task.bytes,
                videos = group.toImmutableList(),
                hasAlternativeDubbings = group.any { it.dubbing != task.dubbing },
            )
        }
    }

    suspend fun setWatchedThrough(
        animeId: Int,
        video: AnimeVideo,
        videos: List<AnimeVideo>,
        progress: DetailsWatchProgressIndex,
        watched: Boolean,
        meta: EpisodeMeta,
        signedIn: Boolean,
    ): Boolean = handler.setWatchedThrough(buildEpisodeGroups(videos), video.episode, { progress }, watched) { episode, group ->
        if (watched) {
            handler.markWatched(animeId, episode, group, video.dubbing, progress.bestFor(group), meta, signedIn)
        } else {
            handler.unmarkWatched(animeId, episode, group, signedIn)
        }
    }

    suspend fun toggle(
        animeId: Int,
        video: AnimeVideo,
        group: List<AnimeVideo>,
        progress: AnimeWatchProgress?,
        meta: EpisodeMeta,
        signedIn: Boolean,
    ): Boolean = if (progress?.isWatchedProgress() == true) {
        handler.unmarkWatched(animeId, video.episode, group, signedIn)
    } else {
        handler.markWatched(animeId, video.episode, group, video.dubbing, progress, meta, signedIn)
    }
}
