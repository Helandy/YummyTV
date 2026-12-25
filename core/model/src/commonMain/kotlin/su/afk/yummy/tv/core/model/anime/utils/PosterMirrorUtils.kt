package su.afk.yummy.tv.core.model.anime.utils

import kotlin.concurrent.Volatile

/**
 * Конфигурация дополнительных фолбэков постеров (опциональное S3/CDN-зеркало `:external:s3mirror`).
 */
object PosterMirrorConfig {
    @Volatile
    var extraFallbackProvider: ((posterId: String) -> List<String>)? = null

    @Volatile
    var preferExtraFirst: Boolean = false

    @Volatile
    var extraMirrorBaseUrls: List<String> = emptyList()
}

/** Постер yani любого вида и формата (`posters/mega/1.avif`, `posters/full/1.jpg`): хост, числовой id и хвост (`?v=…`). */
private val YANI_POSTER = Regex("""^https?://([^/?#]+)/posters/[a-z]+/(\d+)\.[a-z0-9]+(\?.*)?$""", RegexOption.IGNORE_CASE)

/** Постер на S3/CDN-зеркале с опциональным префиксом бакета (`.../posters/mega/1.avif`). */
private val STATIC_MIRROR_POSTER = Regex("""^https?://[^/?#]+(?:/[^?#]*)?/posters/mega/(\d+)\.avif(?:\?.*)?$""", RegexOption.IGNORE_CASE)

/** Это ссылка на постер через дополнительное S3/CDN-зеркало. */
fun isStaticMirrorPosterUrl(url: String): Boolean =
    PosterMirrorConfig.extraMirrorBaseUrls.any { base ->
        url.startsWith("$base/posters/mega/", ignoreCase = true)
    }

/** Дополнительные запасные URL (например, S3/CDN-зеркало) по `id` постера из [yaniUrl]. */
fun posterExtraFallbackUrls(yaniUrl: String): List<String> {
    val posterId = YANI_POSTER.find(yaniUrl)?.groupValues?.get(2) ?: return emptyList()
    return PosterMirrorConfig.extraFallbackProvider?.invoke(posterId).orEmpty()
}

/**
 * Ключ кэша картинки для постера yani: `yani-poster:<id>`; `null`, если ссылка не про постер. Хост, вид (`mega`/`full`),
 * формат и `?v=…` в ключ не входят. Постер с таким id не меняется (новый постер получает новый id), поэтому одна и та же
 * картинка из любого источника цепочки (API, `static.yani.tv`, S3-зеркало) ложится в кэш под одним ключом: при смене хоста
 * yani или недоступном CDN уже скачанный постер берётся из кэша, а не теряется.
 */
fun yaniPosterCacheKey(url: String): String? =
    (YANI_POSTER.find(url)?.groupValues?.get(2) ?: STATIC_MIRROR_POSTER.find(url)?.groupValues?.get(1))
        ?.let { "yani-poster:$it" }
