package su.afk.yummy.tv.domain.player.model.opensubtitles

/** Кандидат тайтла из Cinemeta, найденный по названию при отсутствии или ручном редактировании IMDb id. */
data class OpenSubtitlesCandidateTitle(
    val imdbId: String,
    val title: String,
    val year: String? = null,
    val mediaType: OpenSubtitlesMediaType = OpenSubtitlesMediaType.SERIES,
)
