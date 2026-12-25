package su.afk.yummy.tv.feature.player.model

import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesCandidateTitle
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesItem
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesMediaType

/** Состояние поиска субтитров OpenSubtitles в меню плеера (общее для Mobile и TV). */
data class OpenSubtitlesUiState(
    val queryText: String = "",
    val language: String = "ru",
    val mediaType: OpenSubtitlesMediaType = OpenSubtitlesMediaType.SERIES,
    val season: Int = 1,
    val episode: Int = 1,
    val resolvedImdbId: String? = null,
    val resolvedTitle: String? = null,
    val candidates: List<OpenSubtitlesCandidateTitle> = emptyList(),
    val items: List<OpenSubtitlesItem> = emptyList(),
    val totalAvailableCount: Int = 0,
    val isLoading: Boolean = false,
    val downloadingItemId: String? = null,
    val errorMessage: String? = null,
    val hasSearched: Boolean = false,
)
