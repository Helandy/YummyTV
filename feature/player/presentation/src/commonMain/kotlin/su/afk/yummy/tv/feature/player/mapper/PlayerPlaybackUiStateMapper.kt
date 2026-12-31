package su.afk.yummy.tv.feature.player.mapper

import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import su.afk.yummy.tv.core.common.episode.episodeGroupKey
import su.afk.yummy.tv.core.common.player.withoutPlayerPrefix
import su.afk.yummy.tv.core.utils.formatting.millisToClockTime
import su.afk.yummy.tv.domain.player.utils.maxVideoHeightOrNull
import su.afk.yummy.tv.feature.player.PlayerSkips
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.model.PlayerEpisodeItem
import su.afk.yummy.tv.feature.player.model.PlayerFinalEpisodeAction
import su.afk.yummy.tv.feature.player.model.PlayerPlaybackUiState
import su.afk.yummy.tv.feature.player.utils.PlayerStripEpisode
import su.afk.yummy.tv.feature.player.utils.QualityAdaptationPolicy
import su.afk.yummy.tv.feature.player.utils.activeBalancer
import su.afk.yummy.tv.feature.player.utils.activeBalancerName
import su.afk.yummy.tv.feature.player.utils.activeDubbing
import su.afk.yummy.tv.feature.player.utils.activeDubbingEpisodes
import su.afk.yummy.tv.feature.player.utils.activeDubbingName
import su.afk.yummy.tv.feature.player.utils.activeEpisode
import su.afk.yummy.tv.feature.player.utils.activeEpisodeSource
import su.afk.yummy.tv.feature.player.utils.activeIframeUrl
import su.afk.yummy.tv.feature.player.utils.activeQuality
import su.afk.yummy.tv.feature.player.utils.activeScreenshotUrl
import su.afk.yummy.tv.feature.player.utils.activeVideoId
import su.afk.yummy.tv.feature.player.utils.adaptiveLimitLabel
import su.afk.yummy.tv.feature.player.utils.adaptiveQualityActive
import su.afk.yummy.tv.feature.player.utils.displayedBalancerIndices
import su.afk.yummy.tv.feature.player.utils.episodeProgress
import su.afk.yummy.tv.feature.player.utils.globalDubbingEpisodeNumbers
import su.afk.yummy.tv.feature.player.utils.globalDubbingNames
import su.afk.yummy.tv.feature.player.utils.globalDubbingSourceNames
import su.afk.yummy.tv.feature.player.utils.globalDubbingViews
import su.afk.yummy.tv.feature.player.utils.isBalancerAvailableForEpisode
import su.afk.yummy.tv.feature.player.utils.isDreamerscastMaster
import su.afk.yummy.tv.feature.player.utils.isDubbingAvailableForEpisode
import su.afk.yummy.tv.feature.player.utils.isExtraSourceBalancer
import su.afk.yummy.tv.feature.player.utils.isFinalAvailableEpisode
import su.afk.yummy.tv.feature.player.utils.mergedWatchProgress
import su.afk.yummy.tv.feature.player.utils.nextEpisodeOtherDubbingSource
import su.afk.yummy.tv.feature.player.utils.normalizedSourceSelection
import su.afk.yummy.tv.feature.player.utils.playerStripEpisodes
import su.afk.yummy.tv.feature.player.utils.streamQualities
import su.afk.yummy.tv.feature.player.utils.withExtraSourceName

fun PlayerState.State.toPlayerPlaybackUiState(
    playerNamePrefix: String,
    connectionErrorMessage: String = "",
): PlayerPlaybackUiState {
    // Ошибка из-за отсутствия сети: плеер и озвучка тут ни при чём, и заголовок «плеер вернул ошибку» вводит в заблуждение.
    val isConnectionError = connectionErrorMessage.isNotEmpty() && playerError == connectionErrorMessage
    val selection = normalizedSourceSelection(this)
    val activeDubbingName = activeDubbingName(this)
    val activeEpisodes = activeDubbingEpisodes(this)
    val stripEpisodes = playerStripEpisodes(this)
    val activeEpisode = activeEpisode(this)
    val sourceUi = buildSourcePickerUi(playerNamePrefix, activeDubbingName, activeEpisode)
    val url = streamUrl.orEmpty()
    val qualities = streamQualities(this)
    val activeQuality = activeQuality(this)
    val selectedUrl = activeQuality?.let(qualities::get) ?: url
    // Метку высоты читаем отдельно, чтобы смена лимита не меняла ключ MediaItem и не сбрасывала буфер.
    val playbackMaster = url.takeIf { !isOfflinePlayback && !isLocalFile && it.isDreamerscastMaster() }
    val canChangePlayer = sourceUi.balancerNames.size > 1
    val canChangeDubbing = sourceUi.dubbingNames.size > 1

    return PlayerPlaybackUiState(
        activeIframeUrl = activeIframeUrl(this),
        activeEpisode = activeEpisode,
        activeEpisodeFlags = episodeFlags[activeEpisode.episodeGroupKey()]?.takeIf { it.filler || it.recap },
        activeVideoId = activeVideoId(this),
        activeDubbing = activeDubbingName,
        activeDubbingLabel = streamSourceLabel?.takeIf { it.isNotBlank() } ?: activeDubbingName,
        activeBalancerName = activeBalancerName(this),
        activeBalancerLabel = activeBalancerName(this).removePrefix(playerNamePrefix).withoutPlayerPrefix(),
        isDownloaded = isOfflinePlayback && !isLocalFile,
        activeScreenshotUrl = activeScreenshotUrl(this),
        activeSkips = activeEpisodeSource(this)?.skips ?: PlayerSkips.Empty,
        hasPrevEpisode = selection.episodeIndex > 0,
        hasNextEpisode = selection.episodeIndex < activeEpisodes.lastIndex,
        episodes = buildEpisodeStripItems(stripEpisodes),
        currentEpisodeIndex = stripEpisodes.indexOfFirst { it.available && it.episode === activeEpisodeSource(this) }
            .coerceAtLeast(0),
        nextEpisodeDubbing = resolveNextEpisodeDubbing(selection.episodeIndex < activeEpisodes.lastIndex),
        finalEpisodeAction = resolveFinalEpisodeAction(activeEpisode),
        dubbingNames = sourceUi.dubbingNames.toImmutableList(),
        dubbingEpisodeCounts = sourceUi.dubbingEpisodeCounts.toImmutableList(),
        dubbingViews = sourceUi.dubbingViews.toImmutableList(),
        dubbingSourceNames = sourceUi.dubbingSourceNames.toImmutableList(),
        dubbingAvailability = sourceUi.dubbingAvailability.toImmutableList(),
        currentDubbingIndex = sourceUi.dubbingNames.indexOf(activeDubbingName)
            .takeIf { it >= 0 }
            ?: selection.dubbingIndex,
        balancerNames = sourceUi.balancerNames.toImmutableList(),
        balancerAvailability = sourceUi.balancerAvailability.toImmutableList(),
        balancerExternal = sourceUi.balancerExternal.toImmutableList(),
        currentBalancerIndex = sourceUi.balancerIndices.indexOf(selection.balancerIndex)
            .takeIf { it >= 0 }
            ?: 0,
        qualityLabels = qualities.keys.toImmutableList(),
        activeQuality = activeQuality,
        adaptiveQuality = adaptiveQualityActive(this),
        adaptiveCeilingHeight = adaptiveCeilingHeight,
        adaptiveLimitLabel = adaptiveLimitLabel(qualities.keys, adaptiveCeilingHeight),
        adaptiveLimitBest = adaptiveCeilingHeight >= QualityAdaptationPolicy.DEFAULT_CEILING_HEIGHT,
        playbackUrl = playbackMaster ?: selectedUrl,
        videoHeightCap = selectedUrl.maxVideoHeightOrNull()?.takeIf { playbackMaster != null },
        videoHeightPinned = playbackMaster != null && !adaptiveQualityActive(this),
        errorBalancerLabel = resolveErrorBalancerLabel(playerNamePrefix, isConnectionError),
        canChangePlayer = canChangePlayer && !isConnectionError,
        canChangeDubbing = canChangeDubbing && !isConnectionError,
        canChangeQuality = playerError != null && playerError == decoderErrorMessage && qualities.size > 1,
        showRecoveryHint = isPlaybackRecovering && showChangePlayerHint &&
            (canChangePlayer || canChangeDubbing),
        errorResumePositionMs = resolveErrorResumePositionMs(),
    )
}

private fun PlayerState.State.resolveNextEpisodeDubbing(hasNextInDubbing: Boolean): String? = if (hasNextInDubbing) {
    null
} else {
    nextEpisodeOtherDubbingSource(this)?.let { source ->
        sourceGraph.balancers[source.balancerIndex].dubbings[source.dubbingIndex].name
    }
}

private fun PlayerState.State.resolveFinalEpisodeAction(activeEpisode: String): PlayerFinalEpisodeAction =
    if (isFinalAvailableEpisode(this, activeEpisode) && animeId > 0) {
        finalEpisodeAction
    } else {
        PlayerFinalEpisodeAction.None
    }

private fun PlayerState.State.resolveErrorBalancerLabel(
    playerNamePrefix: String,
    isConnectionError: Boolean,
): String? = activeBalancerName(this).removePrefix(playerNamePrefix).withoutPlayerPrefix()
    .withExtraSourceName(activeIframeUrl(this))
    .takeIf { it.isNotBlank() && !isOfflinePlayback && !isConnectionError }

private fun PlayerState.State.resolveErrorResumePositionMs(): Long = playbackPositionMs.takeIf { it > 0L }
    ?: resumeFromMs.takeIf { it > 0L }
    ?: 0L

private data class SourcePickerUi(
    val dubbingNames: List<String>,
    val dubbingEpisodeCounts: List<Int>,
    val dubbingViews: List<Int>,
    val dubbingSourceNames: List<String>,
    val dubbingAvailability: List<Boolean>,
    val balancerIndices: List<Int>,
    val balancerNames: List<String>,
    val balancerAvailability: List<Boolean>,
    val balancerExternal: List<Boolean>,
)

private fun PlayerState.State.buildSourcePickerUi(
    playerNamePrefix: String,
    activeDubbingName: String,
    activeEpisode: String,
): SourcePickerUi {
    val activeDubbing = activeDubbing(this)
    val dubbingNames = globalDubbingNames(this).ifEmpty {
        activeBalancer(this)?.dubbings?.map { it.name }.orEmpty()
    }
    val episodeNumbers = dubbingNames.map { name ->
        globalDubbingEpisodeNumbers(this, name).ifEmpty {
            activeDubbing?.episodes?.map { it.number }.orEmpty()
        }
    }
    val balancerIndices = displayedBalancerIndices(this)
    // Имена для показа: без общего префикса «Плеер», как во всех списках и кнопках UI.
    val balancerNames = balancerIndices.map { index ->
        sourceGraph.balancers.getOrNull(index)?.name.orEmpty().removePrefix(playerNamePrefix).withoutPlayerPrefix()
    }
    return SourcePickerUi(
        dubbingNames = dubbingNames,
        dubbingEpisodeCounts = episodeNumbers.map { it.distinct().size },
        dubbingViews = dubbingNames.map { name -> globalDubbingViews(this, name) },
        dubbingSourceNames = dubbingNames.map { name -> globalDubbingSourceNames(this, name, playerNamePrefix) },
        dubbingAvailability = dubbingNames.map { name -> isDubbingAvailableForEpisode(this, name, activeEpisode) },
        balancerIndices = balancerIndices,
        balancerNames = balancerNames,
        balancerAvailability = balancerIndices.map { index ->
            isBalancerAvailableForEpisode(this, index, activeDubbingName, activeEpisode)
        },
        balancerExternal = balancerIndices.map { index ->
            sourceGraph.balancers.getOrNull(index)?.isExtraSourceBalancer() == true
        },
    )
}

private fun PlayerState.State.buildEpisodeStripItems(stripEpisodes: List<PlayerStripEpisode>) =
    if (stripEpisodes.size > 1) {
        val mergedProgress = sourceGraph.mergedWatchProgress(animeId, watchProgress)
        stripEpisodes.mapIndexed { index, (episode, available) ->
            PlayerEpisodeItem(
                index = index,
                number = episode.number,
                available = available,
                screenshotUrl = episode.screenshotUrl,
                progress = mergedProgress.episodeProgress(episode.number),
                durationLabel = episode.durationSeconds?.takeIf { it > 0 }?.times(1_000L)?.millisToClockTime(),
                flags = episodeFlags[episode.number.episodeGroupKey()]?.takeIf { it.filler || it.recap },
            )
        }.toImmutableList()
    } else {
        persistentListOf()
    }
