package su.afk.yummy.tv.data.update.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

@Serializable
data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String,
    @SerialName("body") val body: String? = null,
    @SerialName("prerelease") val prerelease: Boolean = false,
    @SerialName("draft") val draft: Boolean = false,
    @SerialName("published_at") val publishedAt: String? = null,
    @SerialName("assets") val assets: List<Asset> = emptyList(),
    @Transient val needsAssetLookup: Boolean = false,
) {
    @Serializable
    data class Asset(
        @SerialName("browser_download_url") val browserDownloadUrl: String,
    )
}
