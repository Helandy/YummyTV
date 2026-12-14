package su.afk.yummy.tv.source.movy.data.mapper

import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.source.availability.domain.model.SourceAvailability

/** Сохраняем только постоянный ключ серии. Ссылки CDN запрашиваются при запуске. */
internal fun SourceAvailability.movyVideos(sub: String, dub: String): List<AnimeVideo> =
    variants.filter { it.key == "sub" || it.key == "dub" }.flatMap { variant ->
        variant.episodes.filter { it.number > 0 }.map { episode ->
            val url = "source://movy/$key/${episode.number}/${variant.key}"
            AnimeVideo(
                id = -(url.hashCode() and Int.MAX_VALUE) - 1,
                episode = episode.number.toString(),
                dubbing = if (variant.key == "dub") dub else sub,
                player = "Movy",
                playerId = null,
                iframeUrl = url,
                durationSeconds = null,
            )
        }
    }
