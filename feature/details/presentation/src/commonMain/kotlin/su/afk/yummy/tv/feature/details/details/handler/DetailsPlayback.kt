package su.afk.yummy.tv.feature.details.details.handler

import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.feature.details.details.model.DetailsPlayerSelection

internal class DetailsPlayback(
    val confirmOpen: suspend (AnimeVideo) -> Boolean,
    private val select: (AnimeVideo, List<AnimeVideo>, String?) -> DetailsPlayerSelection,
    private val prepare: (AnimeVideo, String, Int, String, Long) -> () -> Unit,
    val openDownload: (Long) -> Unit,
) {
    fun selectPlayer(
        video: AnimeVideo,
        allVideos: List<AnimeVideo>,
        rememberedAnime4kDubbing: String? = null,
    ) = select(video, allVideos, rememberedAnime4kDubbing)

    // Подготовка перехода может идти в фоне, сам переход выполняется на главном потоке.
    fun prepareNavigation(
        video: AnimeVideo,
        animeTitle: String,
        animeId: Int,
        posterUrl: String,
        resumeFromMs: Long = 0L,
    ) = prepare(video, animeTitle, animeId, posterUrl, resumeFromMs)
}
