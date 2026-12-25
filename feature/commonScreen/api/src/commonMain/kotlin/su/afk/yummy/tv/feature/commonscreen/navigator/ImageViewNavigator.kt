package su.afk.yummy.tv.feature.commonscreen.navigator

import androidx.navigation3.runtime.NavKey

/** Общая реализация фабрики маршрутов просмотра изображений для Android и Desktop. */
class ImageViewNavigator : IImageViewNavigator {
    override fun invoke(
        imageUrl: String,
        imageUrls: List<String>,
        selectedIndex: Int?,
        service: String?,
        creatorName: String?,
        postId: String?,
        postTitle: String?,
        thumbnailUrls: Map<String, String>,
    ): NavKey {
        val copied = imageUrls.toList()
        val allUrls = copied.ifEmpty { listOf(imageUrl) }
        val rawIndex = selectedIndex ?: allUrls.indexOf(imageUrl).coerceAtLeast(0)
        val index = if (allUrls.isEmpty()) 0 else rawIndex.coerceIn(allUrls.indices)
        return CommonScreenDestination.ImageViewDest(
            imageUrls = allUrls,
            selectedIndex = index,
            service = service,
            creatorName = creatorName,
            postId = postId,
            postTitle = postTitle,
            thumbnailUrls = thumbnailUrls.toMap(),
        )
    }

    override fun galleryWithFallbacks(
        imageUrls: List<String>,
        selectedIndex: Int,
        fallbackUrls: List<List<String>>,
    ): NavKey {
        require(imageUrls.isNotEmpty())
        require(fallbackUrls.size == imageUrls.size)
        val copied = imageUrls.toList()
        return CommonScreenDestination.ImageViewDest(
            imageUrls = copied,
            selectedIndex = selectedIndex.coerceIn(copied.indices),
            fallbackUrls = fallbackUrls.map { it.toList() },
        )
    }
}
