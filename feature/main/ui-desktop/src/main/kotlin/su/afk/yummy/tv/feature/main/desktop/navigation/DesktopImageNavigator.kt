package su.afk.yummy.tv.feature.main.desktop.navigation

import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.feature.commonscreen.navigator.IImageViewNavigator

internal class DesktopImageNavigator : IImageViewNavigator {
    override fun invoke(
        imageUrl: String,
        imageUrls: List<String>,
        selectedIndex: Int?,
        service: String?,
        creatorName: String?,
        postId: String?,
        postTitle: String?,
        thumbnailUrls: Map<String, String>,
    ): NavKey = desktopImageDestination(
        imageUrl, imageUrls, selectedIndex, service, creatorName, postId, postTitle, thumbnailUrls,
    )

    override fun galleryWithFallbacks(
        imageUrls: List<String>,
        selectedIndex: Int,
        fallbackUrls: List<List<String>>,
    ): NavKey {
        require(imageUrls.isNotEmpty())
        require(fallbackUrls.size == imageUrls.size)
        return DesktopNavKey.ImageView(
            imageUrls = imageUrls.toList(),
            selectedIndex = selectedIndex.coerceIn(imageUrls.indices),
            fallbackUrls = fallbackUrls.map { it.toList() },
        )
    }

}
