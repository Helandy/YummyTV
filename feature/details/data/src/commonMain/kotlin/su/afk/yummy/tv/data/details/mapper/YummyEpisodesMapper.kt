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
 * Накладывает перевод из [YummyEpisodeDto.translations] для [language] (`ru`, `en`, `uk`/`ua`):
 * - `ru`: `ru -> en`
 * - `uk`: `uk -> en -> ru`
 * - `en`: `en -> ru`
 */
internal fun YummyEpisodesDto.applyLanguage(language: String): YummyEpisodesDto {
    val normalized = when (val code = language.trim().lowercase().substringBefore('-').substringBefore('_')) {
        "ua" -> "uk"
        "" -> "ru"
        else -> code
    }
    return copy(
        episodes = episodes.map { ep ->
            val ru = ep.translations?.get("ru")
            val en = ep.translations?.get("en")
            val ruTitle = ep.title?.takeIf { it.isNotBlank() } ?: ru?.title?.takeIf { it.isNotBlank() }
            val ruOverview = ep.overview?.takeIf { it.isNotBlank() } ?: ru?.overview?.takeIf { it.isNotBlank() }
            val enTitle = en?.title?.takeIf { it.isNotBlank() }
            val enOverview = en?.overview?.takeIf { it.isNotBlank() }

            val title: String?
            val overview: String?
            when (normalized) {
                "ru" -> {
                    title = ruTitle ?: enTitle
                    overview = ruOverview ?: enOverview
                }

                "uk" -> {
                    val uk = ep.translations?.get("uk")
                    title = uk?.title?.takeIf { it.isNotBlank() } ?: enTitle ?: ruTitle
                    overview = uk?.overview?.takeIf { it.isNotBlank() } ?: enOverview ?: ruOverview
                }

                "en" -> {
                    title = enTitle ?: ruTitle
                    overview = enOverview ?: ruOverview
                }

                else -> {
                    val tr = ep.translations?.get(normalized)
                    title = tr?.title?.takeIf { it.isNotBlank() } ?: ruTitle ?: enTitle
                    overview = tr?.overview?.takeIf { it.isNotBlank() } ?: ruOverview ?: enOverview
                }
            }
            ep.copy(title = title, overview = overview)
        },
    )
}
