package su.afk.yummy.tv.data.videodownload.utils

import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadItem

/**
 * Определяет, какие `ExtraVideoRepository` нужно опрашивать при обновлении ссылки загрузки:
 * - `source://<sourceId>/…` → только конкретный источник `<sourceId>`;
 * - базовый источник Yani (`videoId > 0`, не `source://`) → пустой набор (extra-источники не нужны);
 * - нестандартный extra-источник (`videoId < 0`, не `source://`, например Rutube внутри Amedia) → `null` (все extra).
 */
internal fun VideoDownloadItem.refreshExtraSourceIds(): Set<String>? {
    val sourceId = iframeUrl.extraSourceIdOrNull()
    return when {
        sourceId != null -> setOf(sourceId)
        videoId > 0 -> emptySet()
        else -> null
    }
}

internal fun String.extraSourceIdOrNull(): String? {
    if (!startsWith(EXTRA_SOURCE_SCHEME, ignoreCase = true)) return null
    return substring(EXTRA_SOURCE_SCHEME.length)
        .substringBefore('/')
        .trim()
        .lowercase()
        .takeIf(String::isNotBlank)
}

private const val EXTRA_SOURCE_SCHEME = "source://"
