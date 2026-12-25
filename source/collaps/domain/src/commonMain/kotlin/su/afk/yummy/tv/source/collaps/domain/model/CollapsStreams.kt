package su.afk.yummy.tv.source.collaps.domain.model

/**
 * Разрешённые потоки серии Collaps: [qualities] отсортированы по возрастанию высоты (лучшее — последнее),
 * [headers] передаются в ExoPlayer для загрузки сегментов и субтитров с CDN Collaps.
 */
data class CollapsStreams(
    val url: String,
    val headers: Map<String, String>,
    val qualities: LinkedHashMap<String, String>,
    val subtitles: List<CollapsSubtitle>,
)
