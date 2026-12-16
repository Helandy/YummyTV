package su.afk.yummy.desktop.handler

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import su.afk.yummy.desktop.DesktopServices
import su.afk.yummy.desktop.model.DesktopAnimeDestination
import su.afk.yummy.desktop.model.Section
import su.afk.yummy.playback.DesktopPlaybackEngine
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import java.util.prefs.Preferences

/**
 * Контроллер верхнего уровня Desktop-окна: управляет навигационным стеком, состоянием
 * боковой панели и запуском плеера/загрузок вне Composable-слоя.
 */
internal class DesktopAppController(
    private val services: DesktopServices,
    private val engine: DesktopPlaybackEngine,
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
        engine.open(uri)
        detailsStack.clear()
        closeDiscussions()
        section = Section.Player
    }

    fun enqueueDownload(title: String, url: String) {
        services.downloads.enqueue(title, url)
        detailsStack.clear()
        closeDiscussions()
        section = Section.Downloads
    }

    fun playVideo(video: AnimeVideo) {
        playStream(video.iframeUrl)
    }

    fun playStream(stream: String) {
        playerLink = stream
        detailsStack.clear()
        closeDiscussions()
        section = Section.Player
        engine.open(stream)
    }

    fun toggleSidebar(currentlyExpanded: Boolean) {
        val next = !currentlyExpanded
        sidebarExpandedPref = next
        prefs.putBoolean("expanded", next)
    }
}
