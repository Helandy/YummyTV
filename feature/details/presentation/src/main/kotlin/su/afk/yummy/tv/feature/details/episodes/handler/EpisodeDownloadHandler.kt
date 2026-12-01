package su.afk.yummy.tv.feature.details.episodes.handler

import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.first
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.common.player.balancerDisplayComparator
import su.afk.yummy.tv.core.common.player.isAllohaPlayerUrl
import su.afk.yummy.tv.core.common.player.playerDisplayName
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.core.model.settings.VideoDownloadPreset
import su.afk.yummy.tv.core.preferences.settings.VideoDownloadSettingsStore
import su.afk.yummy.tv.core.utils.episode.EpisodeThumbnail
import su.afk.yummy.tv.core.utils.episode.EpisodeThumbnailResolver
import su.afk.yummy.tv.core.utils.kodik.kodikThumbnailIframeUrl
import su.afk.yummy.tv.domain.player.model.PlayerStreamRequest
import su.afk.yummy.tv.domain.player.model.PlayerStreamResolveResult
import su.afk.yummy.tv.domain.player.usecase.ResolvePlayerStreamUseCase
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadQualityOption
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadRequest
import su.afk.yummy.tv.domain.videodownload.usecase.CancelOrDeleteVideoDownloadUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.ClearVideoDownloadErrorUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.EnqueueVideoDownloadUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.PrepareVideoDownloadQualityOptionsUseCase
import su.afk.yummy.tv.feature.details.episodes.EpisodesState
import su.afk.yummy.tv.feature.details.episodes.utils.aggregateDubbingDownloadStatus
import su.afk.yummy.tv.feature.details.episodes.utils.downloadBalancersLabel
import su.afk.yummy.tv.feature.details.episodes.utils.findPresetVideo
import su.afk.yummy.tv.feature.details.episodes.utils.toDownloadDubbingName
import su.afk.yummy.tv.feature.details.episodes.utils.toDownloadPresetLabel
import su.afk.yummy.tv.feature.details.episodes.utils.toDownloadStatusKey
import su.afk.yummy.tv.feature.details.presentation.R
import su.afk.yummy.tv.feature.details.utils.dubbingEpisodeCount
import su.afk.yummy.tv.feature.details.utils.dubbingViews
import javax.inject.Inject

/** Owns source resolution, quality selection and enqueue state for episode downloads. */
internal class EpisodeDownloadHandler @Inject constructor(
    private val resolvePlayerStream: ResolvePlayerStreamUseCase,
    private val prepareDownloadQualities: PrepareVideoDownloadQualityOptionsUseCase,
    private val enqueueVideoDownload: EnqueueVideoDownloadUseCase,
    private val cancelOrDeleteVideoDownload: CancelOrDeleteVideoDownloadUseCase,
    private val clearVideoDownloadError: ClearVideoDownloadErrorUseCase,
    private val downloadSettings: VideoDownloadSettingsStore,
    private val thumbnailResolver: EpisodeThumbnailResolver,
    private val strings: StringProvider,
) {
    private var pendingCandidate: DownloadCandidate? = null
    private var replacementDownloadId: Long? = null

    fun beginNewDownload() {
        replacementDownloadId = null
    }

    fun beginReplacement(downloadId: Long) {
        replacementDownloadId = downloadId
    }

    fun clearPending() {
        pendingCandidate = null
        replacementDownloadId = null
    }

    fun dismissSourcePicker() {
        replacementDownloadId = null
    }

    /**
     * Видео серии под сохранённый пресет тайтла (озвучка + плеер) или `null`, если пресета нет, источника
     * нет у этой серии либо он уже скачивается — тогда нужен обычный выбор.
     */
    suspend fun findPresetVideo(
        animeId: Int,
        videos: List<AnimeVideo>,
        statuses: Map<String, EpisodesState.EpisodeDownloadUiState>,
        resolvingKeys: Set<String>,
    ): AnimeVideo? {
        val preset = runSuspendCatching { downloadSettings.videoDownloadPreset(animeId).first() }.getOrNull()
            ?: return null
        return videos.findPresetVideo(preset, statuses, resolvingKeys)
    }

    /** Подпись пресета для шторки качества: «Озвучка • Плеер». */
    fun presetLabel(video: AnimeVideo): String = video.toDownloadPresetLabel()

    /** Запоминает озвучку и плеер выбранного видео как пресет скачивания тайтла. */
    suspend fun savePreset(animeId: Int, video: AnimeVideo) {
        runSuspendCatching {
            downloadSettings.setVideoDownloadPreset(
                animeId,
                VideoDownloadPreset(dubbing = video.toDownloadDubbingName(), player = video.player),
            )
        }
    }

    /** Сбрасывает пресет: следующее скачивание снова спросит озвучку и плеер. */
    suspend fun clearPreset(animeId: Int) {
        runSuspendCatching { downloadSettings.setVideoDownloadPreset(animeId, null) }
    }

    fun dubbingSelection(
        videos: List<AnimeVideo>,
        statuses: Map<String, EpisodesState.EpisodeDownloadUiState>,
        resolvingKeys: Set<String>,
        excludedDubbing: String? = null,
        /** Все видео тайтла — по ним считаются просмотры и число серий озвучки. */
        allVideos: List<AnimeVideo> = videos,
    ): EpisodesState.EpisodeDownloadDubbingSelection {
        val availableVideos = videos.filter { video ->
            excludedDubbing == null || video.toDownloadDubbingName() != excludedDubbing
        }
        val titleVideosByDubbing = allVideos.groupBy { it.toDownloadDubbingName() }
        val options = availableVideos
            .groupBy { it.toDownloadDubbingName() }
            .entries
            .sortedWith(
                compareByDescending<Map.Entry<String, List<AnimeVideo>>> { (_, group) ->
                    group.sumOf { it.views ?: 0 }
                }.thenBy { (dubbing, _) -> dubbing },
            )
            .map { (dubbing, group) ->
                val titleVideos = titleVideosByDubbing[dubbing].orEmpty()
                EpisodesState.EpisodeDownloadDubbingOption(
                    videos = group.toImmutableList(),
                    title = dubbing,
                    subtitle = group.downloadBalancersLabel(titleVideos.ifEmpty { group })
                        .takeIf { it.isNotBlank() && it != dubbing },
                    status = group.aggregateDubbingDownloadStatus(statuses),
                    resolving = group.all { it.toDownloadStatusKey() in resolvingKeys },
                    views = titleVideos.dubbingViews(),
                    episodeCount = titleVideos.dubbingEpisodeCount(),
                )
            }
        return EpisodesState.EpisodeDownloadDubbingSelection(
            episode = videos.firstOrNull()?.episode.orEmpty(),
            options = options.toImmutableList(),
            hasAlternativeDubbings = excludedDubbing != null,
        )
    }

    fun balancerSelection(
        videos: List<AnimeVideo>,
        statuses: Map<String, EpisodesState.EpisodeDownloadUiState>,
        resolvingKeys: Set<String>,
        /** Все видео тайтла — по ним считаются просмотры балансера, как в пикере деталки. */
        allVideos: List<AnimeVideo> = videos,
    ): EpisodesState.EpisodeDownloadBalancerSelection {
        val viewsByPlayer = allVideos
            .groupingBy { it.player }
            .fold(0) { sum, video -> sum + (video.views ?: 0) }
        val options = videos
            .sortedWith(
                balancerDisplayComparator<AnimeVideo>(
                    playerName = { it.player },
                    iframeUrl = { it.iframeUrl },
                    views = { viewsByPlayer[it.player] ?: 0 },
                )
                    .thenBy { it.playerId ?: Int.MAX_VALUE }
                    .thenBy { it.id },
            )
            .map { video ->
                val key = video.toDownloadStatusKey()
                EpisodesState.EpisodeDownloadBalancerOption(
                    video = video,
                    title = video.player.playerDisplayName().ifBlank { video.dubbing },
                    subtitle = null,
                    status = statuses[key],
                    resolving = key in resolvingKeys,
                )
            }
        val firstVideo = videos.firstOrNull()
        return EpisodesState.EpisodeDownloadBalancerSelection(
            episode = firstVideo?.episode.orEmpty(),
            dubbing = firstVideo?.dubbing?.ifBlank { firstVideo.player }.orEmpty(),
            options = options.toImmutableList(),
        )
    }

    suspend fun prepare(video: AnimeVideo): EpisodeDownloadPrepareResult {
        val key = video.toDownloadStatusKey()
        return runSuspendCatching {
            when (
                val result = resolvePlayerStream(
                    PlayerStreamRequest(
                        iframeUrl = video.iframeUrl,
                        autoQualityLabel = strings.get(R.string.details_quality_auto),
                    ),
                )
            ) {
                is PlayerStreamResolveResult.Stream -> prepareQualitySelection(video, result)
                is PlayerStreamResolveResult.KodikBlocked -> EpisodeDownloadPrepareResult.Failure(
                    key,
                    result.message ?: strings.get(R.string.details_download_resolve_error),
                )

                is PlayerStreamResolveResult.Unavailable -> EpisodeDownloadPrepareResult.Failure(
                    key,
                    result.message ?: strings.get(R.string.details_download_dubbing_unavailable),
                )

                is PlayerStreamResolveResult.Failed,
                PlayerStreamResolveResult.Unsupported,
                    -> EpisodeDownloadPrepareResult.Failure(
                    key,
                    strings.get(R.string.details_download_resolve_error),
                )
            }
        }.getOrElse { error ->
            EpisodeDownloadPrepareResult.Failure(
                key,
                error.localizedMessage ?: strings.get(R.string.details_download_resolve_error),
            )
        }
    }

    suspend fun enqueue(
        option: EpisodesState.EpisodeDownloadQualityOption,
        animeId: Int,
        animeTitle: String,
        posterUrl: String,
        episodeVideos: List<AnimeVideo>,
    ): EpisodeDownloadEnqueueResult {
        val candidate = pendingCandidate ?: return EpisodeDownloadEnqueueResult.MissingCandidate
        val quality = candidate.options.firstOrNull {
            it.label == option.label && it.url == option.url
        } ?: return EpisodeDownloadEnqueueResult.MissingCandidate
        val video = candidate.video
        val screenshotUrl = thumbnailResolver.resolveUrl(
            EpisodeThumbnail(
                animeId = animeId,
                episode = video.episode,
                iframeUrl = episodeVideos.kodikThumbnailIframeUrl().orEmpty(),
            ),
        ).orEmpty()
        val request = VideoDownloadRequest(
            animeId = animeId,
            animeTitle = animeTitle,
            posterUrl = posterUrl,
            episode = video.episode,
            videoId = video.id,
            playerName = video.player,
            playerId = video.playerId,
            dubbing = video.dubbing,
            iframeUrl = video.iframeUrl,
            screenshotUrl = screenshotUrl,
            quality = quality,
            headers = quality.headers.ifEmpty { candidate.headers },
            skips = video.skips,
        )
        replacementDownloadId?.let { downloadId ->
            if (mutationFailed { cancelOrDeleteVideoDownload(downloadId) }) {
                return EpisodeDownloadEnqueueResult.ReplacementDeleteFailed
            }
        }
        val enqueueFailed = mutationFailed { enqueueVideoDownload(request) }
        clearPending()
        return if (enqueueFailed) {
            EpisodeDownloadEnqueueResult.EnqueueFailed
        } else {
            EpisodeDownloadEnqueueResult.Success
        }
    }

    suspend fun delete(downloadId: Long) {
        cancelOrDeleteVideoDownload(downloadId)
    }

    suspend fun clearError(downloadId: Long) {
        clearVideoDownloadError(downloadId)
    }

    fun downloadStatusKey(video: AnimeVideo): String = video.toDownloadStatusKey()

    fun downloadDubbingName(video: AnimeVideo): String = video.toDownloadDubbingName()

    private fun prepareQualitySelection(
        video: AnimeVideo,
        result: PlayerStreamResolveResult.Stream,
    ): EpisodeDownloadPrepareResult {
        val key = video.toDownloadStatusKey()
        val isAlloha = video.player.isAllohaPlayerUrl() || video.iframeUrl.isAllohaPlayerUrl()
        val options = prepareDownloadQualities(
            streamUrl = result.url,
            qualityMap = result.qualities,
            qualityHeaders = result.qualityHeaders,
            numericQualitiesOnly = isAlloha,
        )
        if (options.isEmpty()) {
            pendingCandidate = null
            return EpisodeDownloadPrepareResult.Failure(
                key,
                strings.get(R.string.details_download_resolve_error),
            )
        }
        pendingCandidate = DownloadCandidate(video, options, result.headers)
        return EpisodeDownloadPrepareResult.Ready(
            key = key,
            selection = EpisodesState.EpisodeDownloadQualitySelection(
                videoId = video.id,
                episode = video.episode,
                options = options.map {
                    EpisodesState.EpisodeDownloadQualityOption(
                        it.label,
                        it.url,
                    )
                }.toImmutableList(),
            ),
        )
    }

    private suspend fun mutationFailed(block: suspend () -> Unit): Boolean = runSuspendCatching {
        block()
        false
    }.getOrElse {
        true
    }

    private data class DownloadCandidate(
        val video: AnimeVideo,
        val options: List<VideoDownloadQualityOption>,
        val headers: Map<String, String>,
    )
}

internal sealed interface EpisodeDownloadPrepareResult {
    val key: String

    data class Ready(
        override val key: String,
        val selection: EpisodesState.EpisodeDownloadQualitySelection,
    ) : EpisodeDownloadPrepareResult

    data class Failure(
        override val key: String,
        val message: String,
    ) : EpisodeDownloadPrepareResult
}

internal enum class EpisodeDownloadEnqueueResult {
    Success,
    ReplacementDeleteFailed,
    EnqueueFailed,
    MissingCandidate,
}
