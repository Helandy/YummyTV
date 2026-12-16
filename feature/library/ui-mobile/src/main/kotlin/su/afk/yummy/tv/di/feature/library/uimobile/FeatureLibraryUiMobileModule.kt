package su.afk.yummy.tv.di.feature.library.uimobile

import org.koin.dsl.module
import su.afk.yummy.tv.feature.library.IMobileLibraryEntry
import su.afk.yummy.tv.feature.library.mobile.navigator.LibraryNavRegistrar

val featureLibraryUiMobileModule = module {
    factory { LibraryNavRegistrar() }
    factory<IMobileLibraryEntry> { get<LibraryNavRegistrar>() }
}
