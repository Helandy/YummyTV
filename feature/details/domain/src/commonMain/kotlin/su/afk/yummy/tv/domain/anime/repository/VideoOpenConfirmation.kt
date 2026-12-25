package su.afk.yummy.tv.domain.anime.repository

import su.afk.yummy.tv.core.model.anime.AnimeVideo

/** Источник может отменить открытие плеера. Для чужих видео возвращает true. */
fun interface VideoOpenConfirmation {
    suspend fun confirmOpen(video: AnimeVideo): Boolean
}
