package su.afk.yummy.tv.feature.main.desktop.navigation

import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.model.comments.CommentTargetType
import su.afk.yummy.tv.core.navigation.root.RootTab

sealed interface DesktopNavKey : NavKey {
    data class Root(val tab: RootTab) : DesktopNavKey
    data class SectionRoot(val section: String) : DesktopNavKey
    data class Details(val animeId: Int) : DesktopNavKey
    data class Episodes(val animeId: Int, val pendingEpisode: String? = null) : DesktopNavKey
    data class Screenshots(val animeId: Int) : DesktopNavKey
    data class Subscriptions(val animeId: Int) : DesktopNavKey
    data class ViewingOrder(val animeId: Int) : DesktopNavKey
    data class Comments(
        val targetType: CommentTargetType,
        val targetId: Int,
        val totalCount: Int? = null,
        val showDetailsAction: Boolean = false,
    ) : DesktopNavKey
    data class Reviews(val animeId: Int) : DesktopNavKey
    data class ImageView(
        val imageUrls: List<String>,
        val selectedIndex: Int,
        val service: String? = null,
        val creatorName: String? = null,
        val postId: String? = null,
        val postTitle: String? = null,
        val thumbnailUrls: Map<String, String> = emptyMap(),
        val fallbackUrls: List<List<String>> = emptyList(),
    ) : DesktopNavKey
    data class Player(
        val streamUrl: String,
        val resumeFromMs: Long = 0L,
        val animeId: Int = 0,
        val episode: String = "",
        val videoId: Int = 0,
        val animeTitle: String = "",
        val posterUrl: String = "",
        val playerName: String = "",
        val dubbing: String = "",
        val screenshotUrl: String = "",
    ) : DesktopNavKey
    data object Schedule : DesktopNavKey
    data object Downloads : DesktopNavKey
    data object Settings : DesktopNavKey
    data object NoOp : DesktopNavKey
}
