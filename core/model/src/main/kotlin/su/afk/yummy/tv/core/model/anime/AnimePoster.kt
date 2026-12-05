package su.afk.yummy.tv.core.model.anime

import su.afk.yummy.tv.core.model.anime.utils.PosterMirrorConfig
import su.afk.yummy.tv.core.model.anime.utils.normalizeYaniStaticUrl
import su.afk.yummy.tv.core.model.anime.utils.posterExtraFallbackUrls
import su.afk.yummy.tv.core.model.anime.utils.yaniStaticPosterFallback

data class AnimePoster(
    val small: String?,
    val medium: String?,
    val big: String?,
    val fullsize: String?,
    val mega: String?,
)

/**
 * Ссылки на постер для показа в UI, «водопадом»: версия `mega` из API (у устройств с AVIF это AVIF, у остальных yani
 * подставляет в неё полный JPEG), затем тот же путь на `static.yani.tv` ([yaniStaticPosterFallback], если API отдал
 * другой хост картинок), затем дополнительные фолбэки (опциональное S3/CDN-зеркало). При [PosterMirrorConfig.preferExtraFirst]
 * дополнительные фолбэки ставятся первыми. К следующей ссылке картинка переходит при ошибке предыдущей.
 */
fun AnimePoster?.posterUrls(): List<String> {
    val url = this?.mega?.takeIf { it.isNotBlank() }?.let(::normalizeYaniStaticUrl) ?: return emptyList()
    val base = listOfNotNull(url, yaniStaticPosterFallback(url))
    val extra = posterExtraFallbackUrls(url)
    if (extra.isEmpty()) return base
    return if (PosterMirrorConfig.preferExtraFirst) {
        (extra + base).distinct()
    } else {
        (base + extra).distinct()
    }
}

/** Ссылка на постер для записи строкой: версия `mega` (см. [posterUrls]); `null`, если её нет. */
fun AnimePoster?.defaultUrl(): String? = this?.mega?.takeIf { it.isNotBlank() }?.let(::normalizeYaniStaticUrl)
