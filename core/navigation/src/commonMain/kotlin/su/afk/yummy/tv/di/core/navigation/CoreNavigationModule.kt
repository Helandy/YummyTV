package su.afk.yummy.tv.di.core.navigation

import org.koin.dsl.module
import su.afk.yummy.tv.core.navigation.di.NavManagerDiModule
import su.afk.yummy.tv.core.navigation.manager.BackStackHost
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.navigation.manager.NavigationManager
import su.afk.yummy.tv.core.navigation.root.RootTab

val coreNavigationModule = module {
    factory<RootTab> { NavManagerDiModule.provideInitialRoot() }
    single<NavigationManager> { NavManagerDiModule.provideNavigationManager(roots = get(), initialRoot = get()) }
    single<INavigationManager> { NavManagerDiModule.provideINavigationManager(navigationManager = get()) }
    single<BackStackHost> { NavManagerDiModule.provideBackStackHost(navigationManager = get()) }
}
