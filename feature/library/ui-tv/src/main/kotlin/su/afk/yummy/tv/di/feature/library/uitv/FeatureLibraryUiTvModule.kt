package su.afk.yummy.tv.di.feature.library.uitv

import org.koin.dsl.module
import su.afk.yummy.tv.feature.library.ITvLibraryEntry
import su.afk.yummy.tv.feature.library.tv.navigator.LibraryNavRegistrar

val featureLibraryUiTvModule = module {
    factory { LibraryNavRegistrar() }
    factory<ITvLibraryEntry> { get<LibraryNavRegistrar>() }
}
