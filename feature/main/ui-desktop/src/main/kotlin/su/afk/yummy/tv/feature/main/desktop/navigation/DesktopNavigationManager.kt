package su.afk.yummy.tv.feature.main.desktop.navigation

import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.feature.main.desktop.handler.DesktopAppController

/** Shared navigation calls and direct Desktop UI actions use the controller's same stacks. */
class DesktopNavigationManager : INavigationManager {
    private var controller: DesktopAppController? = null
    private val pending = ArrayDeque<(DesktopAppController) -> Unit>()

    internal fun attach(target: DesktopAppController) {
        controller = target
        while (pending.isNotEmpty()) pending.removeFirst()(target)
    }
    internal fun detach(target: DesktopAppController) { if (controller === target) controller = null }

    private fun dispatch(action: (DesktopAppController) -> Unit) {
        val target = controller
        if (target == null) pending.addLast(action) else action(target)
    }

    override val roots: Map<RootTab, NavKey> = RootTab.entries.associateWith { DesktopNavKey.Root(it) }
    override val backStack: List<NavKey> get() = controller?.backStack ?: listOf(roots.getValue(RootTab.HOME))
    override val appBackStack: List<NavKey> get() = controller?.appBackStack.orEmpty()
    override val currentRoot: RootTab get() = controller?.currentRoot ?: RootTab.HOME
    override fun stack(root: RootTab): List<NavKey> = controller?.stack(root) ?: listOf(roots.getValue(root))

    override fun navigate(dest: NavKey) = dispatch { it.navigate(dest) }
    override fun navigateApp(dest: NavKey) = dispatch { it.navigate(dest, overlay = true) }
    override fun navigateDetail(dest: NavKey) = dispatch { target ->
        val top = target.backStack.lastOrNull()
        if (top != null && top != dest && top::class == dest::class) target.replaceDestination(dest)
        else target.navigate(dest)
    }
    override fun replace(dest: NavKey) = dispatch { it.replaceDestination(dest) }
    override fun back() = dispatch { it.navigateBack() }
    override fun backTwo() = dispatch { it.backTwo() }
    override fun popBackTo(dest: NavKey, inclusive: Boolean) = dispatch { it.popBackTo(dest, inclusive) }
    override fun popToRoot() = dispatch { it.popToRoot() }
    override fun resetRoot(root: RootTab) = dispatch { it.resetRoot(root) }
    override fun switchRoot(root: RootTab, reselectPopToRoot: Boolean) = dispatch { it.switchRoot(root, reselectPopToRoot) }
    override fun restoreRoot(root: RootTab) = dispatch { it.switchRoot(root, reselectPopToRoot = false) }
    override fun replaceRoot(root: RootTab, dest: NavKey) = dispatch { it.replaceRoot(root, dest) }
    override fun resetAllRoots() = dispatch { it.resetAllRoots() }
}
