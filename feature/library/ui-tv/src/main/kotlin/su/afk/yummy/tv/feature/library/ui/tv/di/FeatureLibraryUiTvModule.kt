package su.afk.yummy.tv.feature.library.ui.tv.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.library.ITvLibraryEntry
import su.afk.yummy.tv.feature.library.ui.tv.navigator.LibraryNavRegistrar

val featureLibraryUiTvModule = module {
    factory { LibraryNavRegistrar() }
    factory<ITvLibraryEntry> { get<LibraryNavRegistrar>() }
}
