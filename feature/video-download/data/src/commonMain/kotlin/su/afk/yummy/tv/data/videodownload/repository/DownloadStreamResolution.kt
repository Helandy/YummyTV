package su.afk.yummy.tv.data.videodownload.repository

internal sealed interface DownloadStreamResolution {
    data class Stream(
        val url: String,
        val headers: Map<String, String>,
        val qualities: LinkedHashMap<String, String>?,
        val qualityHeaders: Map<String, Map<String, String>>,
        val numericQualitiesOnly: Boolean,
        val allowsQualityFallbackToHighest: Boolean,
        val reusesHeadersOnRefresh: Boolean,
    ) : DownloadStreamResolution

    data class Failure(
        val message: String,
        val diagnostic: String? = null,
    ) : DownloadStreamResolution
}
