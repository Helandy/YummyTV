package su.afk.yummy.tv.di.feature.library.data

import org.koin.dsl.module
import su.afk.yummy.tv.data.library.repository.AndroidAnimeListFiles
import su.afk.yummy.tv.data.library.repository.AnimeListFiles

val featureLibraryDataModule = module {
    includes(featureLibraryCommonDataModule)
    factory<AnimeListFiles> { AndroidAnimeListFiles(get()) }
}
