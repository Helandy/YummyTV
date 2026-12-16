package su.afk.yummy.tv.domain.player.model.opensubtitles

/** Итог поиска субтитров в OpenSubtitles v3 (включая найденных кандидатов тайтла при поиске по названию). */
data class OpenSubtitlesSearchResult(
    val items: List<OpenSubtitlesItem> = emptyList(),
    val totalAvailableCount: Int = 0,
    val usedImdbId: String? = null,
    val resolvedTitle: String? = null,
    val candidates: List<OpenSubtitlesCandidateTitle> = emptyList(),
    val mediaType: OpenSubtitlesMediaType = OpenSubtitlesMediaType.SERIES,
    val season: Int = 1,
    val episode: Int = 1,
)
