package su.afk.yummy.tv.feature.main.desktop.handler

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.feature.main.desktop.model.DesktopAnimeDestination
import su.afk.yummy.tv.feature.main.desktop.model.Section
import su.afk.yummy.tv.feature.main.desktop.navigation.DesktopNavKey
import java.util.prefs.Preferences

/**
 * Контроллер верхнего уровня Desktop-окна: управляет навигационным стеком, состоянием
 * боковой панели и запуском плеера/загрузок вне Composable-слоя.
 */
internal class DesktopAppController(
    private val openMedia: (DesktopNavKey.Player) -> Unit,
    private val prefs: Preferences = Preferences.userRoot().node("su/afk/yummy/desktop"),
) {
    var section by mutableStateOf(Section.Home)
        private set

    private val detailsStack = mutableStateListOf<DesktopAnimeDestination>()
    val currentDetails: DesktopAnimeDestination? get() = detailsStack.lastOrNull()

    var openCommentsForAnimeId by mutableStateOf<Int?>(null)
        private set

    var openReviewsForAnimeId by mutableStateOf<Int?>(null)
        private set

    var playerLink by mutableStateOf("")
        private set

    var sidebarExpandedPref by mutableStateOf(prefs.getBoolean("expanded", true))
        private set

    fun selectSection(target: Section) {
        section = target
        detailsStack.clear()
        closeDiscussions()
    }

    fun openDetails(destination: DesktopAnimeDestination) {
        val top = detailsStack.lastOrNull()
        if (top != null && top.id == destination.id) {
            detailsStack[detailsStack.lastIndex] = DesktopAnimeDestination(
                id = destination.id,
                title = destination.title.ifBlank { top.title },
                posterUrl = destination.posterUrl ?: top.posterUrl,
            )
        } else {
            detailsStack.add(destination)
        }
        closeDiscussions()
    }

    fun navigateBack() {
        closeDiscussions()
        if (detailsStack.isNotEmpty()) {
            detailsStack.removeAt(detailsStack.lastIndex)
        }
    }

    fun openComments(animeId: Int) {
        openReviewsForAnimeId = null
        openCommentsForAnimeId = animeId
    }

    fun openReviews(animeId: Int) {
        openCommentsForAnimeId = null
        openReviewsForAnimeId = animeId
    }

    fun closeDiscussions() {
        openCommentsForAnimeId = null
        openReviewsForAnimeId = null
    }

    fun updatePlayerLink(value: String) {
        playerLink = value
    }

    fun openLocalFile(uri: String) {
        playerLink = ""
        openMedia(DesktopNavKey.Player(uri))
        detailsStack.clear()
        closeDiscussions()
        section = Section.Player
    }

    fun playVideo(video: AnimeVideo, title: String, posterUrl: String?) {
        val details = currentDetails
        playStream(
            DesktopNavKey.Player(
                streamUrl = video.iframeUrl,
                animeId = details?.id ?: 0,
                episode = video.episode,
                videoId = video.id,
                animeTitle = title.ifBlank { details?.title.orEmpty() },
                posterUrl = (posterUrl ?: details?.posterUrl).orEmpty(),
                playerName = video.player,
                dubbing = video.dubbing,
            ),
        )
    }

    fun playStream(player: DesktopNavKey.Player) {
        playerLink = player.streamUrl
        detailsStack.clear()
        closeDiscussions()
        section = Section.Player
        openMedia(player)
    }

    fun toggleSidebar(currentlyExpanded: Boolean) {
        val next = !currentlyExpanded
        sidebarExpandedPref = next
        prefs.putBoolean("expanded", next)
    }
}
