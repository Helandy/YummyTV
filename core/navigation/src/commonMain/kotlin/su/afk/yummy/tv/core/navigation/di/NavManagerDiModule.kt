package su.afk.yummy.tv.core.navigation.di

import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.navigation.manager.BackStackHost
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.navigation.manager.NavigationManager
import su.afk.yummy.tv.core.navigation.root.RootTab

object NavManagerDiModule {

    fun provideInitialRoot(): RootTab = RootTab.HOME

    internal fun provideNavigationManager(
        roots: Map<RootTab, NavKey>,
        initialRoot: RootTab,
    ): NavigationManager = NavigationManager(roots = roots, initialRoot = initialRoot)

    internal fun provideINavigationManager(navigationManager: NavigationManager): INavigationManager =
        navigationManager

    internal fun provideBackStackHost(navigationManager: NavigationManager): BackStackHost =
        navigationManager
}
