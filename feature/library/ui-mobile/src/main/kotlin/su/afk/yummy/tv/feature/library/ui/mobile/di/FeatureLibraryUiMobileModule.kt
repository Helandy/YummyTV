package su.afk.yummy.tv.feature.library.ui.mobile.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.library.IMobileLibraryEntry
import su.afk.yummy.tv.feature.library.ui.mobile.navigator.LibraryNavRegistrar

val featureLibraryUiMobileModule = module {
    factory { LibraryNavRegistrar() }
    factory<IMobileLibraryEntry> { get<LibraryNavRegistrar>() }
}
