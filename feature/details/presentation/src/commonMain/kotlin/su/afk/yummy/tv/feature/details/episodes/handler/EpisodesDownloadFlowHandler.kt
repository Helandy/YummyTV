package su.afk.yummy.tv.feature.details.episodes.handler

import kotlinx.collections.immutable.minus
import kotlinx.collections.immutable.plus
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.common.episode.episodeGroupKey
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.feature.details.details.handler.DetailsPlayback
import su.afk.yummy.tv.feature.details.details.model.VideosUiState
import su.afk.yummy.tv.feature.details.episodes.EpisodesState
import su.afk.yummy.tv.feature.details.episodes.utils.isActive
import su.afk.yummy.tv.feature.details.model.DownloadedEpisodeAction
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_download_enqueue_error
import su.afk.yummy.tv.feature.details.resources.details_download_replace_delete_error
import su.afk.yummy.tv.feature.details.resources.details_download_resolving_quality

/**
 * Управляет пошаговым сценарием скачивания серий: пикеры озвучки/балансера/качества, пресет,
 * действия над уже скачанной серией и постановка загрузки в очередь.
 */
internal class EpisodesDownloadFlowHandler(
    private val animeId: Int,
    private val scope: CoroutineScope,
    private val downloadHandler: EpisodeDownloadHandler,
    private val playerNavigationHandler: DetailsPlayback,
    private val stringProvider: StringProvider,
    private val navigateDownloads: () -> Unit,
    private val onDownloadQueued: () -> Unit,
    private val animeMetaProvider: () -> EpisodeMeta,
    private val currentState: () -> EpisodesState.State,
    private val updateState: (EpisodesState.State.() -> EpisodesState.State) -> Unit,
    private val emitEffect: (EpisodesState.Effect) -> Unit,
) {
    private var presetSources: List<AnimeVideo> = emptyList()

    fun startNewDownload(videos: List<AnimeVideo>) {
        downloadHandler.beginNewDownload()
        startEpisodeDownload(videos)
    }

    fun onDownloadedEpisodeSelected(
        videos: List<AnimeVideo>,
        download: EpisodesState.EpisodeDownloadUiState,
    ) {
        val downloadedDubbing = download.dubbing.ifBlank { return }
        updateState {
            copy(
                pendingDownloadedEpisodeAction = DownloadedEpisodeAction(
                    downloadId = download.downloadId,
                    episode = videos.firstOrNull()?.episode.orEmpty(),
                    downloadedDubbing = downloadedDubbing,
                    playerName = download.playerName,
                    qualityLabel = download.qualityLabel,
                    bytesDownloaded = download.bytesDownloaded,
                    videos = videos.toImmutableList(),
                    hasAlternativeDubbings = videos.any {
                        downloadHandler.downloadDubbingName(it) != downloadedDubbing
                    },
                ),
            )
        }
    }

    fun playDownloadedEpisode() {
        val action = currentState().pendingDownloadedEpisodeAction ?: return
        updateState { copy(pendingDownloadedEpisodeAction = null) }
        playerNavigationHandler.openDownload(action.downloadId)
    }

    fun downloadAnotherCopy() {
        val action = currentState().pendingDownloadedEpisodeAction ?: return
        val source = action.videos.firstOrNull {
            currentState().downloadStatuses[downloadHandler.downloadStatusKey(it)]?.downloadId ==
                action.downloadId
        } ?: return
        downloadHandler.beginNewDownload()
        updateState { copy(pendingDownloadedEpisodeAction = null) }
        prepareEpisodeDownload(source, anotherCopy = true)
    }

    fun redownloadDubbing() {
        val action = currentState().pendingDownloadedEpisodeAction ?: return
        downloadHandler.beginReplacement(action.downloadId)
        updateState { copy(pendingDownloadedEpisodeAction = null) }
        showDownloadDubbingPicker(
            videos = action.videos,
            excludedDubbing = action.downloadedDubbing,
        )
    }

    fun deleteDownloadedEpisode() {
        val action = currentState().pendingDownloadedEpisodeAction ?: return
        updateState { copy(pendingDownloadedEpisodeAction = null) }
        scope.launch {
            runSuspendCatching { downloadHandler.delete(action.downloadId) }
                .onFailure {
                    emitEffect(
                        EpisodesState.Effect.ShowToast(
                            stringProvider.getString(Res.string.details_download_replace_delete_error),
                        ),
                    )
                }
        }
    }

    fun onDownloadDubbingSelected(videos: List<AnimeVideo>) {
        updateState { copy(pendingDownloadDubbingSelection = null) }
        showDownloadBalancerPicker(videos)
    }

    fun onDownloadBalancerSelected(
        video: AnimeVideo,
        rememberAsPreset: Boolean,
    ) {
        updateState { copy(pendingDownloadBalancerSelection = null) }
        if (rememberAsPreset) {
            scope.launch { downloadHandler.savePreset(animeId, video) }
        }
        prepareEpisodeDownload(video)
    }

    fun resetDownloadPreset() {
        val selection = currentState().pendingDownloadQualitySelection ?: return
        val episodeVideos = presetSources.filter {
            it.episode.episodeGroupKey() == selection.episode.episodeGroupKey()
        }
        downloadHandler.clearPending()
        updateState { copy(pendingDownloadQualitySelection = null) }
        scope.launch { downloadHandler.clearPreset(animeId) }
        showDownloadDubbingPicker(episodeVideos)
    }

    fun dismissDownloadDubbingPicker() {
        downloadHandler.dismissSourcePicker()
        updateState { copy(pendingDownloadDubbingSelection = null) }
    }

    fun dismissDownloadBalancerPicker() {
        downloadHandler.dismissSourcePicker()
        updateState { copy(pendingDownloadBalancerSelection = null) }
    }

    fun dismissDownloadQualityPicker() {
        downloadHandler.clearPending()
        updateState { copy(pendingDownloadQualitySelection = null) }
    }

    fun openDownloadsScreen() {
        updateState {
            copy(
                pendingDownloadedEpisodeAction = null,
                pendingDownloadQualitySelection = null,
                pendingDownloadBalancerSelection = null,
                pendingDownloadDubbingSelection = null,
            )
        }
        navigateDownloads()
    }

    fun dismissDownloadError(episode: String) {
        val episodeKey = episode.episodeGroupKey()
        val failedDownload = currentState().resolvedDownloadStatuses[episode]
            ?.takeIf {
                it.status == EpisodesState.EpisodeDownloadUiStatus.Failed &&
                    !it.errorMessage.isNullOrBlank()
            }
        updateState { copy(downloadErrors = (downloadErrors - episodeKey).toImmutableMap()) }
        if (failedDownload != null) {
            scope.launch { downloadHandler.clearError(failedDownload.downloadId) }
        }
    }

    fun enqueueSelectedDownload(option: EpisodesState.EpisodeDownloadQualityOption) {
        val episode = currentState().pendingDownloadQualitySelection?.episode
        val episodeKey = episode?.episodeGroupKey()
        val episodeVideos = (currentState().videosState as? VideosUiState.Content)
            ?.videos
            .orEmpty()
            .filter { it.episode == episode }
        val meta = animeMetaProvider()
        scope.launch {
            when (
                downloadHandler.enqueue(
                    option = option,
                    animeId = animeId,
                    animeTitle = meta.animeTitle,
                    posterUrl = meta.posterUrl,
                    episodeVideos = episodeVideos,
                )
            ) {
                EpisodeDownloadEnqueueResult.ReplacementDeleteFailed -> {
                    val message = stringProvider.getString(Res.string.details_download_replace_delete_error)
                    if (episodeKey != null) {
                        updateState {
                            copy(downloadErrors = (downloadErrors + (episodeKey to message)).toImmutableMap())
                        }
                    } else {
                        emitEffect(EpisodesState.Effect.ShowToast(message))
                    }
                }

                EpisodeDownloadEnqueueResult.EnqueueFailed -> {
                    val message = stringProvider.getString(Res.string.details_download_enqueue_error)
                    if (episodeKey != null) {
                        updateState {
                            copy(
                                pendingDownloadQualitySelection = null,
                                downloadErrors = (downloadErrors + (episodeKey to message)).toImmutableMap(),
                            )
                        }
                    } else {
                        emitEffect(EpisodesState.Effect.ShowToast(message))
                        updateState { copy(pendingDownloadQualitySelection = null) }
                    }
                }

                EpisodeDownloadEnqueueResult.Success -> {
                    updateState {
                        copy(
                            pendingDownloadQualitySelection = null,
                            downloadErrors = if (episodeKey != null) {
                                (downloadErrors - episodeKey).toImmutableMap()
                            } else {
                                downloadErrors
                            },
                        )
                    }
                    onDownloadQueued()
                }

                EpisodeDownloadEnqueueResult.MissingCandidate -> Unit
            }
        }
    }

    /**
     * Старт скачивания серии: при сохранённом пресете сразу готовит качества у его источника,
     * иначе открывает выбор озвучки.
     */
    private fun startEpisodeDownload(videos: List<AnimeVideo>) {
        presetSources = videos
        scope.launch {
            val presetVideo = downloadHandler.findPresetVideo(
                animeId = animeId,
                videos = videos,
                statuses = currentState().downloadStatuses,
                resolvingKeys = currentState().resolvingDownloadKeys,
            )
            if (presetVideo == null) {
                showDownloadDubbingPicker(videos)
            } else {
                prepareEpisodeDownload(
                    video = presetVideo,
                    presetLabel = downloadHandler.presetLabel(presetVideo),
                    fallbackVideos = videos,
                )
            }
        }
    }

    private fun showDownloadDubbingPicker(
        videos: List<AnimeVideo>,
        excludedDubbing: String? = null,
    ) {
        val state = currentState()
        val selection = downloadHandler.dubbingSelection(
            videos = videos,
            statuses = state.downloadStatuses,
            resolvingKeys = state.resolvingDownloadKeys,
            excludedDubbing = excludedDubbing,
            allVideos = (state.videosState as? VideosUiState.Content)?.videos ?: videos,
        )
        updateState { copy(pendingDownloadDubbingSelection = selection) }
    }

    private fun showDownloadBalancerPicker(videos: List<AnimeVideo>) {
        val state = currentState()
        val selection = downloadHandler.balancerSelection(
            videos = videos,
            statuses = state.downloadStatuses,
            resolvingKeys = state.resolvingDownloadKeys,
            allVideos = (state.videosState as? VideosUiState.Content)?.videos ?: videos,
        )
        updateState { copy(pendingDownloadBalancerSelection = selection) }
    }

    /**
     * [presetLabel] задан, когда источник взят из пресета; [fallbackVideos] — видео серии, чтобы при
     * неудаче показать обычный выбор озвучки, а не оставить пользователя без пути дальше.
     */
    private fun prepareEpisodeDownload(
        video: AnimeVideo,
        presetLabel: String? = null,
        fallbackVideos: List<AnimeVideo>? = null,
        anotherCopy: Boolean = false,
    ) {
        val key = downloadHandler.downloadStatusKey(video)
        val episodeKey = video.episode.episodeGroupKey()
        val state = currentState()
        if ((!anotherCopy && state.downloadStatuses[key]?.status?.isActive == true) ||
            key in state.resolvingDownloadKeys
        ) {
            return
        }
        scope.launch {
            updateState {
                copy(
                    resolvingDownloadKeys = resolvingDownloadKeys + key,
                    downloadErrors = (downloadErrors - episodeKey).toImmutableMap(),
                )
            }
            emitEffect(
                EpisodesState.Effect.ShowToast(
                    stringProvider.getString(Res.string.details_download_resolving_quality),
                ),
            )
            when (val result = downloadHandler.prepare(video)) {
                is EpisodeDownloadPrepareResult.Ready -> updateState {
                    copy(
                        resolvingDownloadKeys = resolvingDownloadKeys - result.key,
                        pendingDownloadQualitySelection = result.selection.copy(presetLabel = presetLabel),
                    )
                }

                is EpisodeDownloadPrepareResult.Failure -> {
                    updateState {
                        copy(
                            resolvingDownloadKeys = resolvingDownloadKeys - result.key,
                            pendingDownloadQualitySelection = null,
                            downloadErrors = (downloadErrors + (episodeKey to result.message)).toImmutableMap(),
                        )
                    }
                    fallbackVideos?.let { showDownloadDubbingPicker(it) }
                }
            }
        }
    }
}
