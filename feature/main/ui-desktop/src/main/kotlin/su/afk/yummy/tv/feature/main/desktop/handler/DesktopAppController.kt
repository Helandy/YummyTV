package su.afk.yummy.tv.feature.main.desktop.handler

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.feature.account.navigator.MySubscriptionsDestination
import su.afk.yummy.tv.feature.faq.navigator.FaqDestination
import su.afk.yummy.tv.feature.pages.navigator.SitePagesDestination
import su.afk.yummy.tv.feature.main.desktop.model.DesktopAnimeDestination
import su.afk.yummy.tv.feature.main.desktop.model.Section
import su.afk.yummy.tv.feature.main.desktop.navigation.DesktopNavKey
import su.afk.yummy.tv.feature.main.desktop.navigation.DesktopNavigationState
import su.afk.yummy.tv.feature.main.desktop.navigation.DesktopRoute
import su.afk.yummy.tv.feature.main.desktop.navigation.desktopSectionOrNull
import su.afk.yummy.tv.feature.main.desktop.navigation.rootTabOrNull
import su.afk.yummy.tv.feature.watchlater.navigator.WatchLaterDestination
import java.util.prefs.Preferences

/** Owns the navigation state used by both Desktop UI actions and shared ViewModels. */
internal class DesktopAppController(
    private val openMedia: (DesktopNavKey.Player) -> Unit,
    private val prefs: Preferences = Preferences.userRoot().node("su/afk/yummy/desktop"),
) {
    private var navigation by mutableStateOf(DesktopNavigationState())
    val section: Section get() = navigation.section
    val currentRoot: RootTab get() = section.rootTabOrNull() ?: RootTab.HOME
    val backStack: List<NavKey> get() = navigation.activeStack.map { it.key }
    val appBackStack: List<NavKey> get() = navigation.app.map { it.key }

    fun stack(root: RootTab): List<NavKey> = root.desktopSectionOrNull()?.let { target ->
        navigation.stacks.getValue(target).map { it.key }
    } ?: listOf(DesktopNavKey.Root(root))

    val currentDetails: DesktopAnimeDestination?
        get() = navigation.visibleRoutes.asReversed().firstNotNullOfOrNull { it.details }

    val openCommentsDestination: DesktopNavKey.Comments?
        get() = navigation.activeStack.lastOrNull()?.key as? DesktopNavKey.Comments
    // Dialog routes leave their underlying full-screen gallery visible.
    val openScreenshotsAnimeId: Int?
        get() = (navigation.visibleRoutes.asReversed().firstOrNull {
            it.key is DesktopNavKey.Screenshots || it.details != null ||
                it.key == FaqDestination || it.key == SitePagesDestination
        }?.key as? DesktopNavKey.Screenshots)?.animeId

    val openViewingOrderAnimeId: Int?
        get() = (navigation.activeStack.lastOrNull()?.key as? DesktopNavKey.ViewingOrder)?.animeId
    val openSubscriptionsAnimeId: Int?
        get() = (navigation.activeStack.lastOrNull()?.key as? DesktopNavKey.Subscriptions)?.animeId
    val isMySubscriptionsOpen: Boolean get() = navigation.activeStack.lastOrNull()?.key == MySubscriptionsDestination
    val isFaqOpen: Boolean get() = navigation.activeStack.lastOrNull()?.key == FaqDestination
    val isSitePagesOpen: Boolean get() = navigation.activeStack.lastOrNull()?.key == SitePagesDestination
    val openImageDestination: DesktopNavKey.ImageView?
        get() = navigation.activeStack.lastOrNull()?.key as? DesktopNavKey.ImageView
    val openReviewsForAnimeId: Int?
        get() = (navigation.activeStack.lastOrNull()?.key as? DesktopNavKey.Reviews)?.animeId

    var playerLink by mutableStateOf("")
        private set
    var sidebarExpandedPref by mutableStateOf(prefs.getBoolean("expanded", true))
        private set

    /** Sidebar selection dismisses app overlays. Other roots keep their back stacks. */
    fun selectSection(target: Section) {
        navigation = navigation.copy(app = emptyList()).switchSection(target)
    }

    fun switchRoot(root: RootTab, reselectPopToRoot: Boolean = true) {
        val target = root.desktopSectionOrNull() ?: return
        navigation = navigation.switchSection(target, reselectPopToRoot)
    }

    fun openDetails(destination: DesktopAnimeDestination) {
        val key = if (destination.showEpisodes) DesktopNavKey.Episodes(destination.id, destination.pendingEpisode)
            else DesktopNavKey.Details(destination.id)
        openDetailsRoute(key, destination)
    }

    private fun openDetailsRoute(key: NavKey, destination: DesktopAnimeDestination, overlay: Boolean = false) {
        val top = if (overlay) navigation.app.lastOrNull() else navigation.activeStack.lastOrNull()
        val previous = top?.details?.takeIf { it.id == destination.id }
        val merged = destination.copy(
            title = destination.title.ifBlank { previous?.title.orEmpty() },
            posterUrl = destination.posterUrl ?: previous?.posterUrl,
        )
        val route = DesktopRoute(key, merged)
        navigation = if (!overlay && top?.key == key) navigation.replace(route) else navigation.push(route, overlay)
    }

    fun navigate(destination: NavKey, overlay: Boolean = false) {
        when (destination) {
            is DesktopNavKey.Details -> openDetailsRoute(destination, DesktopAnimeDestination(destination.animeId, ""), overlay)
            is DesktopNavKey.Episodes -> openDetailsRoute(
                destination,
                DesktopAnimeDestination(destination.animeId, "", showEpisodes = true, pendingEpisode = destination.pendingEpisode),
                overlay,
            )
            is DesktopNavKey.Comments, is DesktopNavKey.Reviews, is DesktopNavKey.ImageView, is DesktopNavKey.Screenshots, is DesktopNavKey.Subscriptions, is DesktopNavKey.ViewingOrder -> navigation = navigation.push(DesktopRoute(destination), overlay)
            FaqDestination, SitePagesDestination, MySubscriptionsDestination -> navigation = navigation.push(DesktopRoute(destination), overlay)
            is DesktopNavKey.Player -> playStream(destination)
            WatchLaterDestination -> selectSection(Section.WatchLater)
            DesktopNavKey.Schedule -> selectSection(Section.Schedule)
            DesktopNavKey.Downloads -> selectSection(Section.Downloads)
            DesktopNavKey.Settings -> selectSection(Section.Settings)
            is DesktopNavKey.Root -> switchRoot(destination.tab)
            is DesktopNavKey.SectionRoot, DesktopNavKey.NoOp -> Unit
            else -> Unit // A key without a Desktop screen cannot be presented yet.
        }
    }

    private fun routeFor(destination: NavKey): DesktopRoute? = when (destination) {
        is DesktopNavKey.Details -> DesktopRoute(destination, DesktopAnimeDestination(destination.animeId, ""))
        is DesktopNavKey.Episodes -> DesktopRoute(
            destination,
            DesktopAnimeDestination(destination.animeId, "", showEpisodes = true, pendingEpisode = destination.pendingEpisode),
        )
        is DesktopNavKey.Comments, is DesktopNavKey.Reviews, is DesktopNavKey.ImageView, is DesktopNavKey.Screenshots, is DesktopNavKey.Subscriptions, is DesktopNavKey.ViewingOrder, FaqDestination, SitePagesDestination, MySubscriptionsDestination -> DesktopRoute(destination)
        else -> null
    }

    fun replaceDestination(destination: NavKey) {
        val route = routeFor(destination) ?: return
        navigation = navigation.replace(route)
    }

    fun navigateBack() { navigation = navigation.pop() }
    fun backTwo() {
        if (navigation.app.isNotEmpty()) {
            navigation = navigation.copy(app = navigation.app.dropLast(minOf(2, navigation.app.size)))
        } else {
            repeat(2) {
                if (navigation.sectionStack.size > 1) navigation = navigation.withActive(navigation.sectionStack.dropLast(1))
            }
        }
    }
    fun replaceRoot(root: RootTab, destination: NavKey) {
        val target = root.desktopSectionOrNull() ?: return
        val route = routeFor(destination) ?: return
        navigation = navigation.copy(section = target, app = emptyList(), stacks = navigation.stacks + (target to listOf(route)))
    }
    fun popBackTo(destination: NavKey, inclusive: Boolean) { navigation = navigation.popBackTo(destination, inclusive) }
    fun popToRoot() { navigation = navigation.resetSection(section).copy(app = emptyList()) }
    fun resetRoot(root: RootTab) {
        val target = root.desktopSectionOrNull()
        navigation = (target?.let { navigation.resetSection(it) } ?: navigation).copy(app = emptyList())
    }
    fun resetAllRoots() { navigation = DesktopNavigationState() }

    fun openComments(destination: DesktopNavKey.Comments) = navigate(destination)
    fun openReviews(animeId: Int) = navigate(DesktopNavKey.Reviews(animeId))
    fun closeDiscussions() {
        if (openCommentsDestination != null || openReviewsForAnimeId != null) navigateBack()
    }
    fun updatePlayerLink(value: String) { playerLink = value }

    fun openLocalFile(uri: String) {
        playerLink = ""
        navigation = navigation.copy(app = emptyList()).switchSection(Section.Player)
        openMedia(DesktopNavKey.Player(uri))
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
        navigation = navigation.copy(app = emptyList()).switchSection(Section.Player)
        openMedia(player)
    }

    fun toggleSidebar(currentlyExpanded: Boolean) {
        val next = !currentlyExpanded
        sidebarExpandedPref = next
        prefs.putBoolean("expanded", next)
    }
}
