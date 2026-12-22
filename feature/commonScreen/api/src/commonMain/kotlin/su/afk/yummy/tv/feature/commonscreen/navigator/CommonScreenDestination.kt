package su.afk.yummy.tv.feature.commonscreen.navigator

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import su.afk.yummy.tv.core.model.ErrorItem
import su.afk.yummy.tv.core.navigation.scene.FullscreenDestination

object CommonScreenDestination {
    @Serializable
    data class ErrorNavigatorDest(
        val error: ErrorItem,
    ) : NavKey {
        val analyticsParams: Map<String, String>
            get() = buildMap {
                error.code?.let { put("code", it.toString()) }
                error.method?.takeIf { it.isNotBlank() }?.let { put("method", it) }
                put("has_retry", (!error.retryKey.isNullOrBlank()).toString())
            }
    }

    @Serializable
    data class ImageViewDest(
        val imageUrls: List<String>,
        val selectedIndex: Int = 0,
        val service: String? = null,
        val creatorName: String? = null,
        val postId: String? = null,
        val postTitle: String? = null,
        val thumbnailUrls: Map<String, String> = emptyMap(),
        val fallbackUrls: List<List<String>> = emptyList(),
    ) : NavKey, FullscreenDestination
}
