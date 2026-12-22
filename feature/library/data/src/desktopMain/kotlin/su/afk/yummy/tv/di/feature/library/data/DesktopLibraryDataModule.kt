package su.afk.yummy.tv.di.feature.library.data

import org.koin.dsl.module
import su.afk.yummy.tv.data.library.repository.AnimeListFiles
import su.afk.yummy.tv.data.library.repository.DesktopAnimeListFiles

val desktopLibraryDataModule = module {
    includes(featureLibraryCommonDataModule)
    single<AnimeListFiles> { DesktopAnimeListFiles() }
}
