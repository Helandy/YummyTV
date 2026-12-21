package su.afk.yummy.tv.feature.library.ui.desktop.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.library.IDesktopLibraryEntry
import su.afk.yummy.tv.feature.library.ILibraryNavigator
import su.afk.yummy.tv.feature.library.ui.desktop.navigator.LibraryDesktopNavRegistrar
import su.afk.yummy.tv.feature.library.navigator.LibraryNavigator

val featureLibraryDesktopUiModule = module {
    factory { LibraryDesktopNavRegistrar() }
    factory<IDesktopLibraryEntry> { get<LibraryDesktopNavRegistrar>() }
    factory { LibraryNavigator() }
    single<ILibraryNavigator> { get<LibraryNavigator>() }
}
