package su.afk.yummy.tv.source.zetflix.domain.model

/**
 * Разрешённые потоки серии Zetflix: [qualities] отсортированы по возрастанию высоты (лучшее — последнее),
 * [headers] передаются в ExoPlayer для загрузки сегментов с CDN Zetflix.
 */
data class ZetflixStreams(
    val url: String,
    val headers: Map<String, String>,
    val qualities: LinkedHashMap<String, String>,
)
