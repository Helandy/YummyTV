package su.afk.yummy.tv.feature.player.ui.tv.model

import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesCandidateTitle
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesItem
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesMediaType

/** Набор колбэков для страницы поиска OpenSubtitles в боковой панели ТВ-плеера. */
internal class TvOpenSubtitlesActions(
    val onOpened: () -> Unit,
    val onLanguageChange: (String) -> Unit,
    val onQueryChange: (String) -> Unit,
    val onSeasonChange: (Int) -> Unit,
    val onEpisodeChange: (Int) -> Unit,
    val onMediaTypeChange: (OpenSubtitlesMediaType) -> Unit,
    val onCandidateSelected: (OpenSubtitlesCandidateTitle) -> Unit,
    val onSearchSubmit: () -> Unit,
    val onItemSelected: (OpenSubtitlesItem) -> Unit,
)
