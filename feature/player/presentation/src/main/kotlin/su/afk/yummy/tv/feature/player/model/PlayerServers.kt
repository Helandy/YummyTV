package su.afk.yummy.tv.feature.player.model

/** Доступные потоки одной серии и серверы, уже ответившие таймаутом. */
data class PlayerServers(
    val streams: Map<String, LinkedHashMap<String, String>>,
    val selected: String,
    val failed: Set<String> = emptySet(),
    val confirmed: Boolean = false,
)
