package su.afk.yummy.tv.feature.details.screenshots.utils

import su.afk.yummy.tv.core.model.anime.AnimeScreenshot

/** URLs and fallback chains are positional: different cards may share a primary URL. */
data class ScreenshotGallery(
    val urls: List<String>,
    val selectedIndex: Int,
    val fallbacks: List<List<String>>,
)

fun List<AnimeScreenshot>.screenshotGallery(index: Int): ScreenshotGallery? {
    val selected = getOrNull(index)?.url?.takeIf { it.isNotBlank() } ?: return null
    val entries = mapIndexedNotNull { originalIndex, screenshot ->
        val url = screenshot.url?.takeIf { it.isNotBlank() } ?: return@mapIndexedNotNull null
        Triple(originalIndex, url, screenshot.fallbackUrls.filter { it.isNotBlank() }.distinct())
    }
    val selectedIndex = entries.indexOfFirst { it.first == index }
    if (selectedIndex < 0 || entries[selectedIndex].second != selected) return null
    return ScreenshotGallery(entries.map { it.second }, selectedIndex, entries.map { it.third })
}
