package su.afk.yummy.tv.feature.commonscreen.navigator

import androidx.navigation3.runtime.NavKey

interface IImageViewNavigator {
    operator fun invoke(
        imageUrl: String,
        imageUrls: List<String> = emptyList(),
        selectedIndex: Int? = null,
        service: String? = null,
        creatorName: String? = null,
        postId: String? = null,
        postTitle: String? = null,
        thumbnailUrls: Map<String, String> = emptyMap(),
    ): NavKey

    /** Platforms without fallback-aware viewers retain the existing gallery behaviour. */
    fun galleryWithFallbacks(
        imageUrls: List<String>,
        selectedIndex: Int,
        fallbackUrls: List<List<String>>,
    ): NavKey {
        require(imageUrls.isNotEmpty())
        require(fallbackUrls.size == imageUrls.size)
        val index = selectedIndex.coerceIn(imageUrls.indices)
        return invoke(imageUrl = imageUrls[index], imageUrls = imageUrls, selectedIndex = index)
    }

}
