package su.afk.yummy.tv.core.model.anime

/**
 * Идентификаторы тайтла для поиска внешних субтитров (OpenSubtitles):
 * IMDb id, номер сезона и смещение сквозной нумерации серий из TMDB/Fribb.
 */
data class AnimeSubtitleTarget(
    val imdbId: String? = null,
    val seasonNumber: Int? = null,
    val episodeOffset: Int = 0,
)
