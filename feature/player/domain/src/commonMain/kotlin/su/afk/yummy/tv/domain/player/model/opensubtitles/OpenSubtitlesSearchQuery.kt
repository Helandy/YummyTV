package su.afk.yummy.tv.domain.player.model.opensubtitles

/** Параметры поиска субтитров в OpenSubtitles v3. */
data class OpenSubtitlesSearchQuery(
    val imdbId: String? = null,
    val titleQuery: String = "",
    val fallbackTitleQueries: List<String> = emptyList(),
    val mediaType: OpenSubtitlesMediaType = OpenSubtitlesMediaType.SERIES,
    val season: Int = 1,
    val episode: Int = 1,
    val language: String = "ru",
)
