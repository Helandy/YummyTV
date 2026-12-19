package su.afk.yummy.tv.feature.main.desktop.navigation

import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.feature.details.navigator.DetailsRelationKind
import su.afk.yummy.tv.feature.details.navigator.DetailsAuxiliaryKind
import su.afk.yummy.tv.core.model.comments.CommentTargetType
import su.afk.yummy.tv.core.navigation.root.RootTab

sealed interface DesktopNavKey : NavKey {
    data class Root(val tab: RootTab) : DesktopNavKey
    data class SectionRoot(val section: String) : DesktopNavKey
    data class Details(val animeId: Int) : DesktopNavKey
    data class Collection(val collectionId: Int) : DesktopNavKey
    data object CollectionsCatalog : DesktopNavKey
    data class DetailsAuxiliary(
        val animeId: Int,
        val kind: DetailsAuxiliaryKind,
        val episode: String? = null,
    ) : DesktopNavKey
    data class Episodes(val animeId: Int, val pendingEpisode: String? = null) : DesktopNavKey
    data class Screenshots(val animeId: Int) : DesktopNavKey
    data class Subscriptions(val animeId: Int) : DesktopNavKey
    data class ViewingOrder(val animeId: Int) : DesktopNavKey
    data class Similar(val animeId: Int) : DesktopNavKey
    data class Relation(val kind: DetailsRelationKind, val id: Int, val url: String? = null) : DesktopNavKey
    data class Comments(
        val targetType: CommentTargetType,
        val targetId: Int,
        val totalCount: Int? = null,
        val showDetailsAction: Boolean = false,
    ) : DesktopNavKey
    /** Null ID opens the general reviews feed; non-null ID filters it to one anime. */
    data class Reviews(val animeId: Int?) : DesktopNavKey
    data class ReviewDetails(val reviewId: Int) : DesktopNavKey
    data object Posts : DesktopNavKey
    data class PostDetails(val postId: Int) : DesktopNavKey
    data class BloggerVideos(val animeId: Int? = null) : DesktopNavKey
    data class BloggerDetails(val bloggerId: Int) : DesktopNavKey
    data class BloggerVideoDetails(val videoId: Int) : DesktopNavKey
    data object Dialogs : DesktopNavKey
    data class Error(val title: String, val message: String, val retryKey: String? = null) : DesktopNavKey
    data class Chat(val userId: Int, val nickname: String = "", val avatarUrl: String? = null) : DesktopNavKey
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
    data object SiteLinkInput : DesktopNavKey
    data object Schedule : DesktopNavKey
    data object Downloads : DesktopNavKey
    data object Settings : DesktopNavKey
    data object NoOp : DesktopNavKey
}
