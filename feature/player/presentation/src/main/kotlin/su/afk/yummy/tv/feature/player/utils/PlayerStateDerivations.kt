package su.afk.yummy.tv.feature.player.utils

import su.afk.yummy.tv.core.common.episode.episodeGroupKey
import su.afk.yummy.tv.core.common.episode.episodeNumberOrNull
import su.afk.yummy.tv.core.common.player.isStarredBalancer
import su.afk.yummy.tv.core.common.player.isStarredDubbing
import su.afk.yummy.tv.core.common.player.starredFirst
import su.afk.yummy.tv.core.common.player.withoutPlayerPrefix
import su.afk.yummy.tv.domain.player.model.alloha.AllohaSubtitleTrack
import su.afk.yummy.tv.feature.player.PlayerSourceBalancer
import su.afk.yummy.tv.feature.player.PlayerSourceDubbing
import su.afk.yummy.tv.feature.player.PlayerSourceEpisode
import su.afk.yummy.tv.feature.player.PlayerSourceGraph
import su.afk.yummy.tv.feature.player.PlayerSourceSelection
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.model.DubbingSource
import su.afk.yummy.tv.feature.player.model.PlayerArtworkSource

internal fun normalizedSourceSelection(state: PlayerState.State): PlayerSourceSelection =
    state.sourceSelection.normalizedFor(state.sourceGraph.balancers)

internal fun PlayerState.State.withEpisodeSelection(
    selection: PlayerSourceSelection,
): PlayerState.State = copy(
    sourceSelection = selection,
    servers = null,
    dubbingResumeMs = -1L,
    resumeFromMs = 0L,
    playbackPositionMs = 0L,
    playbackDurationMs = 0L,
    allohaAudioTracks = emptyList(),
    selectedAllohaAudioId = null,
    allohaSubtitles = emptyList(),
    selectedAllohaSubtitleIndex = null,
)

internal fun PlayerSourceSelection.toDubbingSource(): DubbingSource =
    DubbingSource(
        balancerIndex = balancerIndex,
        dubbingIndex = dubbingIndex,
        episodeIndex = episodeIndex,
    )

internal fun PlayerSourceSelection.normalizedFor(
    balancers: List<PlayerSourceBalancer>,
): PlayerSourceSelection {
    val balancer = balancerIndex.coerceIn(0, (balancers.size - 1).coerceAtLeast(0))
    val dubbings = balancers.getOrNull(balancer)?.dubbings.orEmpty()
    val dubbing = dubbingIndex.coerceIn(0, (dubbings.size - 1).coerceAtLeast(0))
    val episodes = dubbings.getOrNull(dubbing)?.episodes.orEmpty()
    val episode = episodeIndex.coerceIn(0, (episodes.size - 1).coerceAtLeast(0))
    return PlayerSourceSelection(
        balancerIndex = balancer,
        dubbingIndex = dubbing,
        episodeIndex = episode,
    )
}

/** Позиция видео [videoId] в графе или null, если id неизвестен (`<= 0`) или видео в графе нет. */
internal fun PlayerSourceGraph.selectionForVideo(videoId: Int): PlayerSourceSelection? {
    if (videoId <= 0) return null
    balancers.forEachIndexed { balancerIndex, balancer ->
        balancer.dubbings.forEachIndexed { dubbingIndex, dubbing ->
            val episodeIndex = dubbing.episodes.indexOfFirst { it.id == videoId }
            if (episodeIndex >= 0) {
                return PlayerSourceSelection(
                    balancerIndex = balancerIndex,
                    dubbingIndex = dubbingIndex,
                    episodeIndex = episodeIndex,
                )
            }
        }
    }
    return null
}

internal fun activeBalancer(state: PlayerState.State): PlayerSourceBalancer? {
    val selection = normalizedSourceSelection(state)
    return state.sourceGraph.balancers.getOrNull(selection.balancerIndex)
}

internal fun activeDubbing(state: PlayerState.State): PlayerSourceDubbing? {
    val selection = normalizedSourceSelection(state)
    return activeBalancer(state)?.dubbings?.getOrNull(selection.dubbingIndex)
}

internal fun activeEpisodeSource(state: PlayerState.State): PlayerSourceEpisode? {
    val selection = normalizedSourceSelection(state)
    return activeDubbing(state)?.episodes?.getOrNull(selection.episodeIndex)
}

internal fun activeDubbingEpisodes(state: PlayerState.State): List<PlayerSourceEpisode> =
    activeDubbing(state)?.episodes.orEmpty()

internal fun activeIframeUrl(state: PlayerState.State): String =
    activeEpisodeSource(state)?.iframeUrl.orEmpty()

/** The Alloha subtitle file the user picked, or null when subtitles are off. */
fun PlayerState.State.selectedAllohaSubtitle(): AllohaSubtitleTrack? =
    selectedAllohaSubtitleIndex?.let(allohaSubtitles::getOrNull)

internal fun activeEpisode(state: PlayerState.State): String =
    activeEpisodeSource(state)?.number.orEmpty()

internal fun activeVideoId(state: PlayerState.State): Int =
    activeEpisodeSource(state)?.id ?: 0

internal fun activePlayerId(state: PlayerState.State): Int? =
    activeEpisodeSource(state)?.playerId

internal fun activeScreenshotUrl(state: PlayerState.State): String =
    activeEpisodeSource(state)?.screenshotUrl.orEmpty()

internal fun activeBalancerName(state: PlayerState.State): String =
    activeBalancer(state)?.name.orEmpty()

internal fun activeDubbingName(state: PlayerState.State): String =
    activeDubbing(state)?.name.orEmpty()

internal fun globalDubbingNames(state: PlayerState.State): List<String> =
    state.sourceGraph.balancers
        .flatMap { balancer -> balancer.dubbings.map { it.name } }
        .distinct()
        .sortedWith(
            compareByDescending<String> { dubbingName ->
                globalDubbingViews(state, dubbingName)
            }.thenBy { it }
        )
        .starredFirst { it.isStarredDubbing(state.starredDubbings) }

internal fun globalDubbingEpisodeNumbers(
    state: PlayerState.State,
    dubbingName: String,
): List<String> =
    state.sourceGraph.balancers
        .flatMap { balancer ->
            balancer.dubbings
                .filter { it.name == dubbingName }
                .flatMap { dubbing -> dubbing.episodes.map { it.number } }
        }
        .distinct()

internal fun globalDubbingViews(
    state: PlayerState.State,
    dubbingName: String,
): Int =
    state.sourceGraph.balancers
        .mapNotNull { balancer -> balancer.dubbings.firstOrNull { it.name == dubbingName }?.views }
        .maxOrNull()
        ?: 0

internal fun globalDubbingSourceNames(
    state: PlayerState.State,
    dubbingName: String,
    playerNamePrefix: String,
): String =
    state.sourceGraph.balancers
        .filter { balancer -> balancer.dubbings.any { it.name == dubbingName } }
        .map { it.name.removePrefix(playerNamePrefix).withoutPlayerPrefix() }
        .joinToString(" • ")

internal fun availableBalancerIndices(
    state: PlayerState.State,
    dubbingName: String,
): List<Int> =
    state.sourceGraph.balancers.mapIndexedNotNull { index, balancer ->
        index.takeIf { balancer.dubbings.any { dubbing -> dubbing.name == dubbingName } }
    }

/** Доступные качества стрима: от экстрактора или выведенные из URL. */
internal fun streamQualities(state: PlayerState.State): Map<String, String> =
    state.streamQualityMap
        ?: state.streamUrl?.takeIf(String::isNotBlank)?.let(::deriveQualityUrls).orEmpty()

/** Выбранное качество, а если его нет среди доступных — лучшее доступное. */
internal fun activeQuality(state: PlayerState.State): String? {
    val qualities = streamQualities(state)
    return state.selectedQuality?.takeIf { it in qualities } ?: qualities.keys.lastOrNull()
}

/**
 * Индексы балансеров графа в том порядке, в котором они показаны в UI
 * ([su.afk.yummy.tv.feature.player.model.PlayerPlaybackUiState.balancerNames]): балансеры с активной
 * озвучкой, а если таких нет — все.
 */
internal fun displayedBalancerIndices(state: PlayerState.State): List<Int> =
    availableBalancerIndices(state, activeDubbingName(state))
        .ifEmpty { state.sourceGraph.balancers.indices.toList() }
        .starredFirst { index ->
            state.sourceGraph.balancers[index].name.isStarredBalancer(state.starredBalancers)
        }

internal fun isBalancerAvailableForEpisode(
    state: PlayerState.State,
    balancerIndex: Int,
    dubbingName: String,
    episodeNumber: String,
): Boolean = state.sourceGraph.balancers
    .getOrNull(balancerIndex)
    ?.dubbings
    ?.firstOrNull { it.name == dubbingName }
    ?.episodes
    ?.any { it.number == episodeNumber }
    ?: false

internal fun isDubbingAvailableForEpisode(
    state: PlayerState.State,
    dubbingName: String,
    episodeNumber: String,
): Boolean = state.sourceGraph.balancers.any { balancer ->
    balancer.dubbings
        .firstOrNull { it.name == dubbingName }
        ?.episodes
        ?.any { it.number == episodeNumber }
        ?: false
}

internal fun resolveDubbingSource(
    state: PlayerState.State,
    dubbingName: String,
    episodeNumber: String,
): DubbingSource? {
    val currentSelection = normalizedSourceSelection(state)
    val candidates = state.sourceGraph.balancers.flatMapIndexed { balancerIndex, balancer ->
        balancer.dubbings.mapIndexedNotNull { dubbingIndex, dubbing ->
            if (dubbing.name != dubbingName) return@mapIndexedNotNull null
            val episodeIndex = dubbing.episodes
                .indexOfFirst { it.number == episodeNumber }
                .takeIf { it >= 0 }
                ?: return@mapIndexedNotNull null
            DubbingSource(
                balancerIndex = balancerIndex,
                dubbingIndex = dubbingIndex,
                episodeIndex = episodeIndex,
            )
        }
    }

    return candidates.firstOrNull { it.balancerIndex == currentSelection.balancerIndex }
        ?: candidates.firstOrNull()
}

/**
 * Источник серии [episodeNumber] озвучки [dubbingName]: сначала в текущем балансере, иначе в первом,
 * где она есть. Номера сравниваются по [episodeGroupKey] ("01" и "1" — одна серия).
 */
internal fun resolveEpisodeSource(
    state: PlayerState.State,
    dubbingName: String,
    episodeNumber: String,
): DubbingSource? {
    val key = episodeNumber.episodeGroupKey()
    val currentBalancer = normalizedSourceSelection(state).balancerIndex
    val candidates = state.sourceGraph.balancers.flatMapIndexed { balancerIndex, balancer ->
        balancer.dubbings.mapIndexedNotNull { dubbingIndex, dubbing ->
            if (dubbing.name != dubbingName) return@mapIndexedNotNull null
            val episodeIndex = dubbing.episodes
                .indexOfFirst { it.number.episodeGroupKey() == key }
                .takeIf { it >= 0 }
                ?: return@mapIndexedNotNull null
            DubbingSource(balancerIndex, dubbingIndex, episodeIndex)
        }
    }
    return candidates.firstOrNull { it.balancerIndex == currentBalancer } ?: candidates.firstOrNull()
}

/** Серия ленты: [available] — есть в активном балансере. */
internal data class PlayerStripEpisode(
    val episode: PlayerSourceEpisode,
    val available: Boolean,
)

/**
 * Серии активной озвучки для ленты: серии активного балансера плюс те, что есть только в других
 * балансерах этой же озвучки (они [PlayerStripEpisode.available] = false). Порядок — по номеру.
 */
internal fun playerStripEpisodes(state: PlayerState.State): List<PlayerStripEpisode> {
    val active = activeDubbingEpisodes(state)
    val dubbingName = activeDubbingName(state)
    val activeKeys = active.map { it.number.episodeGroupKey() }.toSet()
    val missing = state.sourceGraph.balancers
        .flatMap { balancer -> balancer.dubbings.filter { it.name == dubbingName }.flatMap { it.episodes } }
        .filter { it.number.episodeGroupKey() !in activeKeys }
        .distinctBy { it.number.episodeGroupKey() }
    val all = active.map { PlayerStripEpisode(it, available = true) } +
        missing.map { PlayerStripEpisode(it, available = false) }
    if (missing.isEmpty()) return all
    return all.sortedBy { it.episode.number.episodeNumberOrNull() ?: Double.MAX_VALUE }
}

/**
 * Источник следующей серии в другой озвучке: когда в активной озвучке серии закончились,
 * берём лучший из [nextEpisodeSourceOptions].
 */
internal fun nextEpisodeOtherDubbingSource(state: PlayerState.State): DubbingSource? =
    nextEpisodeSourceOptions(state).firstOrNull()

/**
 * Все источники серии N+1: сначала эта же озвучка на других балансерах, затем другие озвучки
 * текущего балансера, затем остальные — в порядке графа.
 */
internal fun nextEpisodeSourceOptions(state: PlayerState.State): List<DubbingSource> {
    val nextNumber = activeEpisode(state).toIntOrNull()?.plus(1) ?: return emptyList()
    val selection = normalizedSourceSelection(state)
    val currentDubbingName = activeDubbingName(state)
    val candidates = state.sourceGraph.balancers.flatMapIndexed { balancerIndex, balancer ->
        balancer.dubbings.mapIndexedNotNull { dubbingIndex, dubbing ->
            val episodeIndex = dubbing.episodes
                .indexOfFirst { it.number.toIntOrNull() == nextNumber }
                .takeIf { it >= 0 }
                ?: return@mapIndexedNotNull null
            DubbingSource(
                balancerIndex = balancerIndex,
                dubbingIndex = dubbingIndex,
                episodeIndex = episodeIndex,
            )
        }
    }

    fun DubbingSource.dubbingName(): String =
        state.sourceGraph.balancers[balancerIndex].dubbings[dubbingIndex].name

    return candidates.sortedBy { source ->
        when {
            source.dubbingName() == currentDubbingName -> 0
            source.balancerIndex == selection.balancerIndex -> 1
            else -> 2
        }
    }
}

internal fun isFinalAvailableEpisode(
    state: PlayerState.State,
    activeEpisode: String,
): Boolean {
    val currentNumber = activeEpisode.toIntOrNull()
    val activeIndex = normalizedSourceSelection(state).episodeIndex
    val activeSize = activeDubbingEpisodes(state).size
    if (currentNumber == null) return activeIndex >= activeSize - 1
    val maxNumber = state.sourceGraph.balancers
        .flatMap { balancer -> balancer.dubbings }
        .flatMap { dubbing -> dubbing.episodes }
        .mapNotNull { it.number.toIntOrNull() }
        .maxOrNull()
    return maxNumber == null || currentNumber >= maxNumber
}

internal fun PlayerState.State.artworkSource(): PlayerArtworkSource = PlayerArtworkSource(
    screenshotUrl = activeScreenshotUrl(this),
    episodeUrl = activeIframeUrl(this),
    posterUrl = posterUrl,
    animeId = animeId,
    episode = activeEpisode(this),
)
