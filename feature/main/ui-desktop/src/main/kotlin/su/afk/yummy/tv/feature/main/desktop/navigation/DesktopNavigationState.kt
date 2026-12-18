package su.afk.yummy.tv.feature.main.desktop.navigation

import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.feature.main.desktop.model.DesktopAnimeDestination
import su.afk.yummy.tv.feature.main.desktop.model.Section

/** A route carries optional display metadata without changing the equality of its NavKey. */
internal data class DesktopRoute(val key: NavKey, val details: DesktopAnimeDestination? = null)

internal fun Section.rootTabOrNull(): RootTab? = when (this) {
    Section.Home -> RootTab.HOME
    Section.Catalog -> RootTab.CATALOG
    Section.Community -> RootTab.COMMUNITY
    Section.Posts -> RootTab.POSTS
    Section.Collections -> RootTab.COLLECTIONS
    Section.Schedule -> RootTab.SCHEDULE
    Section.Library -> RootTab.LIBRARY
    Section.History -> RootTab.HISTORY
    Section.Account -> RootTab.ACCOUNT
    Section.Settings -> RootTab.SETTINGS
    Section.WatchLater, Section.Downloads, Section.Player -> null
}

internal fun RootTab.desktopSectionOrNull(): Section? = Section.entries.firstOrNull { it.rootTabOrNull() == this }

internal fun Section.rootKey(): NavKey = rootTabOrNull()?.let(DesktopNavKey::Root)
    ?: DesktopNavKey.SectionRoot(name)

/** Immutable snapshots keep Compose and the navigation interface on the same source of truth. */
internal data class DesktopNavigationState(
    val section: Section = Section.Home,
    val stacks: Map<Section, List<DesktopRoute>> = Section.entries.associateWith { listOf(DesktopRoute(it.rootKey())) },
    val app: List<DesktopRoute> = emptyList(),
) {
    val sectionStack: List<DesktopRoute> get() = stacks.getValue(section)
    val activeStack: List<DesktopRoute> get() = app.ifEmpty { sectionStack }
    val visibleRoutes: List<DesktopRoute> get() = sectionStack + app

    fun switchSection(target: Section, reselectPopToRoot: Boolean = true): DesktopNavigationState = when {
        target == section && reselectPopToRoot -> resetSection(target).copy(app = emptyList())
        else -> copy(section = target)
    }

    fun resetSection(target: Section): DesktopNavigationState =
        copy(stacks = stacks + (target to listOf(DesktopRoute(target.rootKey()))))

    fun withActive(routes: List<DesktopRoute>): DesktopNavigationState =
        if (app.isNotEmpty()) copy(app = routes)
        else copy(stacks = stacks + (section to routes.ifEmpty { listOf(DesktopRoute(section.rootKey())) }))

    fun push(route: DesktopRoute, overlay: Boolean = false): DesktopNavigationState {
        val target = if (overlay) app else activeStack
        if (target.lastOrNull()?.key == route.key) return this
        return if (overlay) copy(app = target + route) else withActive(target + route)
    }

    fun replace(route: DesktopRoute): DesktopNavigationState {
        val target = activeStack
        return withActive(if (target.isEmpty()) listOf(route) else target.dropLast(1) + route)
    }

    fun pop(): DesktopNavigationState = when {
        app.isNotEmpty() -> copy(app = app.dropLast(1))
        sectionStack.size > 1 -> withActive(sectionStack.dropLast(1))
        section != Section.Home -> copy(section = Section.Home)
        else -> this
    }

    fun popBackTo(key: NavKey, inclusive: Boolean): DesktopNavigationState {
        val target = activeStack
        val index = target.indexOfFirst { it.key == key }
        if (index < 0) return this
        return withActive(target.take(if (inclusive) index else index + 1))
    }
}
