package su.afk.yummy.tv.feature.details.episodes.handler

import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString

import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.core.preferences.settings.VideoDownloadSettingsStore
import su.afk.yummy.tv.core.utils.episode.EpisodeThumbnail
import su.afk.yummy.tv.core.utils.episode.EpisodeThumbnailResolver
import su.afk.yummy.tv.domain.player.model.PlayerStreamRequest
import su.afk.yummy.tv.domain.player.model.PlayerStreamResolveResult
import su.afk.yummy.tv.domain.player.usecase.ResolvePlayerStreamUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.CancelOrDeleteVideoDownloadUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.ClearVideoDownloadErrorUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.EnqueueVideoDownloadUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.PrepareVideoDownloadQualityOptionsUseCase
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_download_dubbing_unavailable
import su.afk.yummy.tv.feature.details.resources.details_download_resolve_error
import su.afk.yummy.tv.feature.details.resources.details_quality_auto
internal fun createAndroidEpisodeDownloadHandler(
    resolvePlayerStream: ResolvePlayerStreamUseCase,
    prepareDownloadQualities: PrepareVideoDownloadQualityOptionsUseCase,
    enqueueVideoDownload: EnqueueVideoDownloadUseCase,
    cancelOrDeleteVideoDownload: CancelOrDeleteVideoDownloadUseCase,
    clearVideoDownloadError: ClearVideoDownloadErrorUseCase,
    downloadSettings: VideoDownloadSettingsStore,
    thumbnailResolver: EpisodeThumbnailResolver,
    strings: StringProvider,
): EpisodeDownloadHandler = EpisodeDownloadHandler(
    prepareDownloadQualities = prepareDownloadQualities,
    enqueueVideoDownload = enqueueVideoDownload,
    cancelOrDeleteVideoDownload = cancelOrDeleteVideoDownload,
    clearVideoDownloadError = clearVideoDownloadError,
    downloadSettings = downloadSettings,
    resolutionError = { runBlocking { getString(Res.string.details_download_resolve_error) } },
    thumbnail = { id, episode, url ->
        thumbnailResolver.resolveUrl(EpisodeThumbnail(animeId = id, episode = episode, iframeUrl = url)).orEmpty()
    },
    resolveStream = { url ->
        val request = PlayerStreamRequest(iframeUrl = url, autoQualityLabel = runBlocking { getString(Res.string.details_quality_auto) })
        when (val result = resolvePlayerStream(request)) {
            is PlayerStreamResolveResult.Stream ->
                EpisodeStream.Ready(result.url, result.headers, result.qualities, result.qualityHeaders)
            is PlayerStreamResolveResult.KodikBlocked -> EpisodeStream.Failed(result.message)
            is PlayerStreamResolveResult.Unavailable ->
                EpisodeStream.Failed(result.message ?: runBlocking { getString(Res.string.details_download_dubbing_unavailable) })
            is PlayerStreamResolveResult.Failed, PlayerStreamResolveResult.Unsupported -> EpisodeStream.Failed(null)
        }
    },
)
