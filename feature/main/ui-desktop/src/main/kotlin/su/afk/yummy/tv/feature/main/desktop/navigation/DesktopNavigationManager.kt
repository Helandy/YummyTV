package su.afk.yummy.tv.feature.main.desktop.navigation

import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.feature.main.desktop.handler.DesktopAppController
import su.afk.yummy.tv.feature.main.desktop.model.DesktopAnimeDestination
import su.afk.yummy.tv.feature.main.desktop.model.Section

/**
 * Реализация общего [INavigationManager] для Desktop-окна: транслирует переходы
 * из общих `commonMain` ViewModel в состояние [DesktopAppController].
 */
class DesktopNavigationManager : INavigationManager {
    private var controller: DesktopAppController? = null

    internal fun attach(target: DesktopAppController) {
        controller = target
    }

    internal fun detach(target: DesktopAppController) {
        if (controller === target) controller = null
    }

    override val backStack: List<NavKey> get() = emptyList()
    override val appBackStack: List<NavKey> get() = emptyList()
    override val currentRoot: RootTab
        get() = when (controller?.section) {
            Section.Home -> RootTab.HOME
            Section.Catalog -> RootTab.CATALOG
            Section.Library, Section.History -> RootTab.LIBRARY
            Section.Account -> RootTab.ACCOUNT
            else -> RootTab.HOME
        }
    override val roots: Map<RootTab, NavKey> get() = emptyMap()

    override fun navigate(dest: NavKey) {
        val target = controller ?: return
        when (dest) {
            is DesktopNavKey.Details -> target.openDetails(DesktopAnimeDestination(id = dest.animeId, title = ""))
            is DesktopNavKey.Comments -> target.openComments(dest.animeId)
            is DesktopNavKey.Reviews -> target.openReviews(dest.animeId)
            is DesktopNavKey.Player -> target.playStream(dest.streamUrl, dest.resumeFromMs)
            DesktopNavKey.Schedule -> target.selectSection(Section.Schedule)
            DesktopNavKey.Downloads -> target.selectSection(Section.Downloads)
            DesktopNavKey.Settings -> target.selectSection(Section.Settings)
            DesktopNavKey.NoOp -> Unit
            else -> Unit
        }
    }

    override fun navigateApp(dest: NavKey) = navigate(dest)

    override fun navigateDetail(dest: NavKey) = navigate(dest)

    override fun replace(dest: NavKey) {
        controller?.navigateBack()
        navigate(dest)
    }

    override fun back() {
        controller?.navigateBack()
    }

    override fun backTwo() {
        controller?.navigateBack()
        controller?.navigateBack()
    }

    override fun popBackTo(dest: NavKey, inclusive: Boolean) {
        controller?.navigateBack()
    }

    override fun popToRoot() {
        val target = controller ?: return
        target.selectSection(target.section)
    }

    override fun resetRoot(root: RootTab) = Unit

    override fun switchRoot(root: RootTab, reselectPopToRoot: Boolean) {
        val target = controller ?: return
        val section = when (root) {
            RootTab.HOME -> Section.Home
            RootTab.CATALOG -> Section.Catalog
            RootTab.LIBRARY -> Section.Library
            RootTab.ACCOUNT -> Section.Account
            else -> Section.Home
        }
        target.selectSection(section)
    }

    override fun restoreRoot(root: RootTab) = switchRoot(root)

    override fun replaceRoot(root: RootTab, dest: NavKey) {
        switchRoot(root)
        navigate(dest)
    }

    override fun resetAllRoots() {
        controller?.selectSection(Section.Home)
    }

    override fun stack(root: RootTab): List<NavKey> = emptyList()
}
