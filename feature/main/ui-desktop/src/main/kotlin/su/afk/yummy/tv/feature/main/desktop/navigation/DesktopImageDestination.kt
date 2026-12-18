package su.afk.yummy.tv.feature.main.desktop.navigation

/** Match the shared viewer's initial selection while keeping supplied gallery metadata intact. */
internal fun desktopImageDestination(
    imageUrl: String,
    imageUrls: List<String>,
    selectedIndex: Int?,
    service: String?,
    creatorName: String?,
    postId: String?,
    postTitle: String?,
    thumbnailUrls: Map<String, String>,
): DesktopNavKey.ImageView {
    val urls = imageUrls.ifEmpty { listOf(imageUrl) }.toList()
    val index = (selectedIndex ?: urls.indexOf(imageUrl).coerceAtLeast(0)).coerceIn(urls.indices)
    return DesktopNavKey.ImageView(urls, index, service, creatorName, postId, postTitle, thumbnailUrls.toMap())
}
