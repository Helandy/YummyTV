package su.afk.yummy.tv.data.details.mapper

import su.afk.yummy.tv.core.model.anime.AnimeEpisodeInfo
import su.afk.yummy.tv.data.details.dto.YummyEpisodesDto

/** Ключ — номер серии строкой, как в [su.afk.yummy.tv.core.model.anime.AnimeVideo.episode]. */
internal fun YummyEpisodesDto.toAnimeEpisodeInfoByNumber(): Map<String, AnimeEpisodeInfo> =
    episodes.asSequence()
        .filter { it.episodeNumber > 0 }
        .map { episode ->
            episode.episodeNumber.toString() to AnimeEpisodeInfo(
                number = episode.episodeNumber,
                title = episode.title?.trim()?.takeIf { it.isNotEmpty() },
                description = episode.overview?.trim()?.takeIf { it.isNotEmpty() },
            )
        }
        .filter { (_, info) -> info.title != null || info.description != null }
        .toMap()

/**
 * Накладывает перевод из [YummyEpisodeDto.translations] для [language] (`en`, `uk`/`ua`),
 * сохраняя русский текст там, где перевода нет.
 */
internal fun YummyEpisodesDto.applyLanguage(language: String): YummyEpisodesDto {
    val normalized = when (val code = language.trim().lowercase().substringBefore('-').substringBefore('_')) {
        "ua" -> "uk"
        "" -> "ru"
        else -> code
    }
    return copy(
        episodes = episodes.map { ep ->
            val fallback = ep.translations?.get("ru")
            val tr = if (normalized == "ru") fallback else ep.translations?.get(normalized)
            val baseTitle = ep.title ?: fallback?.title
            val baseOverview = ep.overview ?: fallback?.overview
            ep.copy(
                title = tr?.title?.takeIf { it.isNotBlank() } ?: baseTitle,
                overview = tr?.overview?.takeIf { it.isNotBlank() } ?: baseOverview,
            )
        },
    )
}
