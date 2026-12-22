package su.afk.yummy.tv.feature.details.episodes.handler

internal sealed interface EpisodeStream {
    data class Ready(
        val url: String,
        val headers: Map<String, String>,
        val qualities: LinkedHashMap<String, String>?,
        val qualityHeaders: Map<String, Map<String, String>>,
    ) : EpisodeStream

    data class Failed(val message: String?) : EpisodeStream
}
