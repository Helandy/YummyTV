package su.afk.yummy.tv.core.utils.episode

import su.afk.yummy.tv.core.common.episode.episodeGroupKey
import su.afk.yummy.tv.core.utils.kodik.normalizeIframeUrl

/**
 * Единая модель превью серии для Coil и для [EpisodeThumbnailResolver]: все экраны (серии, «Продолжить», история,
 * «Отложенные», загрузки) описывают серию одинаково, а откуда брать кадр, решает резолвер.
 *
 * [animeId] и [episode] опознают серию (по ним ищутся кадры TMDB и Kodik-видео тайтла); [iframeUrl] и [imageUrl] —
 * подсказки, которые у экрана уже есть: Kodik-iframe серии и готовая картинка (её берут, только если серия не опознана). Ключ кэша общий для серии
 * ([episodeThumbnailCacheKey]): у одной серии на разных экранах разные подсказки (озвучка), а кадр должен быть один и
 * скачиваться один раз.
 */
data class EpisodeThumbnail(
    val animeId: Int = 0,
    val episode: String = "",
    val iframeUrl: String = "",
    val imageUrl: String = "",
) {
    val isEpisodeKnown: Boolean
        get() = animeId > 0 && episode.isNotBlank()

    /** Ключ по iframe: под ним кадр лежит, когда серия не опознана (нет номера или тайтла). */
    val legacyCacheKey: String?
        get() = iframeUrl.takeIf { it.isNotBlank() }?.let { "kodik_thumb:" + normalizeIframeUrl(it) }

    val cacheKey: String
        get() = when {
            isEpisodeKnown -> episodeThumbnailCacheKey(animeId, episode)
            legacyCacheKey != null -> legacyCacheKey!!
            else -> "image_thumb:$imageUrl"
        }

    /** Есть ли вообще за что зацепиться: известная серия, iframe или готовая картинка. */
    val isResolvable: Boolean
        get() = isEpisodeKnown || iframeUrl.isNotBlank() || imageUrl.isNotBlank()
}

/**
 * Ключ превью серии, не зависящий от озвучки: `"01"` и `"1"` — одна серия.
 * v2: кадры TMDB встали первыми в цепочке источников, поэтому прежние кадры Tenrai/Kodik под старым ключом
 * (`episode_thumb:`, `tenrai_thumb:`, `kodik_thumb:`) больше не читаем: иначе диск отдал бы их мимо резолвера.
 * v3: в цепочке появилась своя копия кадра в AVIF (свой хост статики), старые снимки диска отдаются мимо неё.
 */
fun episodeThumbnailCacheKey(
    animeId: Int,
    episode: String,
): String = "episode_thumb_v3:$animeId:${episode.episodeGroupKey()}"
