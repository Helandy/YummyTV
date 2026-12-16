package su.afk.yummy.tv.core.model.anime.utils

import kotlin.concurrent.Volatile

/**
 * Конфигурация статических ассетов (например, сезонный декор аватарки `static/<file>`) с опционального S3/CDN-зеркала.
 * Если модуль `:external:s3mirror` отключён или URL не задан, [candidateUrls] возвращает пустой список.
 */
object StaticAssetMirrorConfig {
    @Volatile
    var urlProvider: ((fileName: String) -> List<String>)? = null

    fun candidateUrls(fileName: String): List<String> {
        val clean = fileName.trim().trimStart('/')
        if (clean.isEmpty()) return emptyList()
        return urlProvider?.invoke(clean).orEmpty()
    }
}
