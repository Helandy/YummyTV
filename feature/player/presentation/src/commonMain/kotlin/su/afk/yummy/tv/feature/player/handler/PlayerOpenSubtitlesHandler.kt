package su.afk.yummy.tv.feature.player.handler

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.core.preferences.settings.PlayerSettingsStore
import su.afk.yummy.tv.domain.anime.repository.AnimeDetailsRepository
import su.afk.yummy.tv.domain.anime.repository.AnimeEpisodeMetadataRepository
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesCandidateTitle
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesItem
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesMediaType
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesSearchQuery
import su.afk.yummy.tv.domain.player.usecase.DownloadOpenSubtitlesTrackUseCase
import su.afk.yummy.tv.domain.player.usecase.SearchOpenSubtitlesUseCase
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.host.PlayerStateHost
import su.afk.yummy.tv.feature.player.model.OpenSubtitlesUiState
import su.afk.yummy.tv.feature.player.resources.Res
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_download_error
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_search_error
import su.afk.yummy.tv.feature.player.utils.activeEpisode

/**
 * Управляет поиском, выбором, скачиванием и сбросом внешних субтитров OpenSubtitles,
 * а также сдвигом тайминга субтитров в плеере.
 */
internal class PlayerOpenSubtitlesHandler(
    private val searchOpenSubtitles: SearchOpenSubtitlesUseCase,
    private val downloadOpenSubtitles: DownloadOpenSubtitlesTrackUseCase,
    private val episodeMetadataRepository: AnimeEpisodeMetadataRepository,
    private val detailsRepository: AnimeDetailsRepository,
    private val settingsStore: PlayerSettingsStore,
    private val strings: StringProvider,
) {
    private var searchJob: Job? = null
    private var downloadJob: Job? = null
    private var lastAutoSearchKey: String? = null
    private var fallbackTitleQueries: List<String> = emptyList()

    val isAvailable: Boolean get() = searchOpenSubtitles.isAvailable

    fun onSheetOpened(host: PlayerStateHost) {
        val state = host.state
        val episodeRaw = activeEpisode(state)
        val key = "${state.animeId}|${state.animeTitle}|$episodeRaw"
        if (lastAutoSearchKey == key && (state.openSubtitles.hasSearched || state.openSubtitles.isLoading)) {
            return
        }
        lastAutoSearchKey = key
        searchJob?.cancel()
        searchJob = host.scope.launch {
            host.update {
                copy(
                    openSubtitles = openSubtitles.copy(
                        isLoading = true,
                        errorMessage = null,
                    ),
                )
            }
            val query = buildInitialQuery(state, episodeRaw)
            host.update {
                copy(
                    openSubtitles = openSubtitles.copy(
                        queryText = query.titleQuery,
                        language = query.language,
                        mediaType = query.mediaType,
                        season = query.season,
                        episode = query.episode,
                        resolvedImdbId = query.imdbId,
                    ),
                )
            }
            executeSearch(host, query)
        }
    }

    fun onLanguageChanged(
        host: PlayerStateHost,
        language: String,
    ) {
        val clean = language.lowercase()
        host.update {
            copy(openSubtitles = openSubtitles.copy(language = clean))
        }
        host.scope.launch {
            runSuspendCatching { settingsStore.setOpenSubtitlesLanguage(clean) }
        }
        if (host.state.openSubtitles.hasSearched || host.state.openSubtitles.resolvedImdbId != null) {
            submitSearch(host, useResolvedImdb = true)
        }
    }

    fun onQueryChanged(
        host: PlayerStateHost,
        query: String,
    ) {
        host.update {
            copy(
                openSubtitles = openSubtitles.copy(
                    queryText = query,
                    resolvedImdbId = null,
                ),
            )
        }
    }

    fun onSeasonChanged(
        host: PlayerStateHost,
        season: Int,
    ) {
        val clamped = season.coerceIn(1, MAX_SEASON_OR_EPISODE)
        if (host.state.openSubtitles.season == clamped) return
        host.update {
            copy(openSubtitles = openSubtitles.copy(season = clamped))
        }
        submitSearch(host, useResolvedImdb = true)
    }

    fun onEpisodeChanged(
        host: PlayerStateHost,
        episode: Int,
    ) {
        val clamped = episode.coerceIn(1, MAX_SEASON_OR_EPISODE)
        if (host.state.openSubtitles.episode == clamped) return
        host.update {
            copy(openSubtitles = openSubtitles.copy(episode = clamped))
        }
        submitSearch(host, useResolvedImdb = true)
    }

    fun onMediaTypeChanged(
        host: PlayerStateHost,
        mediaType: OpenSubtitlesMediaType,
    ) {
        if (host.state.openSubtitles.mediaType == mediaType) return
        host.update {
            copy(
                openSubtitles = openSubtitles.copy(
                    mediaType = mediaType,
                    resolvedImdbId = null,
                ),
            )
        }
        submitSearch(host, useResolvedImdb = false)
    }

    fun onCandidateSelected(
        host: PlayerStateHost,
        candidate: OpenSubtitlesCandidateTitle,
    ) {
        host.update {
            copy(
                openSubtitles = openSubtitles.copy(
                    resolvedImdbId = candidate.imdbId,
                    resolvedTitle = candidate.title,
                    mediaType = candidate.mediaType,
                ),
            )
        }
        submitSearch(host, useResolvedImdb = true)
    }

    fun onSearchSubmitted(host: PlayerStateHost) {
        submitSearch(host, useResolvedImdb = false)
    }

    fun onTrackSelected(
        host: PlayerStateHost,
        item: OpenSubtitlesItem,
        positionMs: Long,
    ) {
        downloadJob?.cancel()
        downloadJob = host.scope.launch {
            host.update {
                copy(
                    openSubtitles = openSubtitles.copy(
                        downloadingItemId = item.id,
                        errorMessage = null,
                    ),
                )
            }
            try {
                val track = downloadOpenSubtitles(item)
                host.update {
                    copy(
                        activeExternalSubtitle = track,
                        selectedAllohaSubtitleIndex = null,
                        subtitleSyncOffsetMs = 0L,
                        playbackPositionMs = positionMs.takeIf { it > 0L } ?: playbackPositionMs,
                        openSubtitles = openSubtitles.copy(
                            downloadingItemId = null,
                            errorMessage = null,
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                host.update {
                    copy(
                        openSubtitles = openSubtitles.copy(
                            downloadingItemId = null,
                            errorMessage = e.message?.takeIf { it.isNotBlank() }
                                ?: strings.getString(Res.string.player_opensubtitles_download_error),
                        ),
                    )
                }
            }
        }
    }

    fun onExternalSubtitleCleared(
        host: PlayerStateHost,
        positionMs: Long,
    ) {
        downloadJob?.cancel()
        if (host.state.activeExternalSubtitle == null) return
        host.update {
            copy(
                activeExternalSubtitle = null,
                subtitleSyncOffsetMs = 0L,
                playbackPositionMs = positionMs.takeIf { it > 0L } ?: playbackPositionMs,
            )
        }
    }

    fun onSubtitleSyncOffsetChanged(
        host: PlayerStateHost,
        offsetMs: Long,
    ) {
        val clamped = offsetMs.coerceIn(MIN_SYNC_OFFSET_MS, MAX_SYNC_OFFSET_MS)
        host.update { copy(subtitleSyncOffsetMs = clamped) }
    }

    fun resetForNewEpisode(host: PlayerStateHost) {
        searchJob?.cancel()
        downloadJob?.cancel()
        lastAutoSearchKey = null
        fallbackTitleQueries = emptyList()
        host.update {
            copy(
                activeExternalSubtitle = null,
                subtitleSyncOffsetMs = 0L,
                openSubtitles = OpenSubtitlesUiState(language = openSubtitles.language),
            )
        }
    }

    private fun submitSearch(
        host: PlayerStateHost,
        useResolvedImdb: Boolean,
    ) {
        searchJob?.cancel()
        val ui = host.state.openSubtitles
        val query = OpenSubtitlesSearchQuery(
            imdbId = ui.resolvedImdbId.takeIf { useResolvedImdb },
            titleQuery = ui.queryText,
            fallbackTitleQueries = if (useResolvedImdb) fallbackTitleQueries else emptyList(),
            mediaType = ui.mediaType,
            season = ui.season,
            episode = ui.episode,
            language = ui.language,
        )
        searchJob = host.scope.launch {
            host.update {
                copy(
                    openSubtitles = openSubtitles.copy(
                        isLoading = true,
                        errorMessage = null,
                    ),
                )
            }
            executeSearch(host, query)
        }
    }

    private suspend fun executeSearch(
        host: PlayerStateHost,
        query: OpenSubtitlesSearchQuery,
    ) {
        try {
            val result = searchOpenSubtitles(query)
            host.update {
                copy(
                    openSubtitles = openSubtitles.copy(
                        isLoading = false,
                        hasSearched = true,
                        errorMessage = null,
                        items = result.items,
                        totalAvailableCount = result.totalAvailableCount,
                        resolvedImdbId = result.usedImdbId ?: openSubtitles.resolvedImdbId,
                        resolvedTitle = result.resolvedTitle ?: openSubtitles.resolvedTitle,
                        candidates = result.candidates.ifEmpty { openSubtitles.candidates },
                        mediaType = result.mediaType,
                        season = result.season,
                        episode = result.episode,
                    ),
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            host.update {
                copy(
                    openSubtitles = openSubtitles.copy(
                        isLoading = false,
                        hasSearched = true,
                        errorMessage = e.message?.takeIf { it.isNotBlank() }
                            ?: strings.getString(Res.string.player_opensubtitles_search_error),
                    ),
                )
            }
        }
    }

    private suspend fun buildInitialQuery(
        state: PlayerState.State,
        episodeRaw: String,
    ): OpenSubtitlesSearchQuery {
        val target = if (state.animeId > 0) {
            runSuspendCatching { episodeMetadataRepository.getAnimeSubtitleTarget(state.animeId) }.getOrNull()
        } else {
            null
        }
        val details = if (state.animeId > 0) {
            runSuspendCatching { detailsRepository.getAnimeDetails(state.animeId) }.getOrNull()
        } else {
            null
        }

        val parsedEpisode = parseEpisodeNumber(episodeRaw)
        val effectiveEpisode = (parsedEpisode + (target?.episodeOffset ?: 0)).coerceAtLeast(1)
        val effectiveSeason = target?.seasonNumber?.coerceAtLeast(1) ?: 1
        val isMovie = details?.type?.lowercase()?.let { it.contains("фильм") || it.contains("movie") } == true
        val mediaType = if (isMovie) OpenSubtitlesMediaType.MOVIE else OpenSubtitlesMediaType.SERIES

        val titleCandidates = buildList {
            // Английские/латинские названия в otherTitles лучше всего ищутся в Cinemeta.
            val otherTitles = details?.otherTitles.orEmpty()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            otherTitles.filter { it.isLatinDominant() }.forEach(::add)
            otherTitles.filterNot { it.isLatinDominant() }.forEach(::add)
            state.animeTitle.trim().takeIf { it.isNotEmpty() }?.let { title ->
                if (title !in this) add(title)
            }
        }
        val primaryTitle = titleCandidates.firstOrNull().orEmpty()
        fallbackTitleQueries = titleCandidates.drop(1)

        return OpenSubtitlesSearchQuery(
            imdbId = target?.imdbId,
            titleQuery = primaryTitle,
            fallbackTitleQueries = fallbackTitleQueries,
            mediaType = mediaType,
            season = effectiveSeason,
            episode = effectiveEpisode,
            language = state.openSubtitles.language.ifBlank { PlayerSettingsStore.DEFAULT_OPEN_SUBTITLES_LANGUAGE },
        )
    }

    private fun parseEpisodeNumber(raw: String): Int =
        Regex("\\d+").find(raw)?.value?.toIntOrNull()?.coerceAtLeast(1) ?: 1

    private fun String.isLatinDominant(): Boolean {
        val letters = count { it.isLetter() }
        if (letters == 0) return false
        val latin = count { it in 'A'..'Z' || it in 'a'..'z' }
        return latin * 2 >= letters
    }

    companion object {
        const val SYNC_OFFSET_STEP_MS = 500L
        const val MIN_SYNC_OFFSET_MS = -30_000L
        const val MAX_SYNC_OFFSET_MS = 30_000L
        private const val MAX_SEASON_OR_EPISODE = 9999
    }
}
