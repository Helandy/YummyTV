package su.afk.yummy.tv.di.feature.library.data

import org.koin.dsl.module
import su.afk.yummy.tv.data.library.repository.AnimeListFiles
import su.afk.yummy.tv.domain.library.model.ExternalListEntry
import su.afk.yummy.tv.domain.library.model.ExternalListFormat
import su.afk.yummy.tv.domain.library.model.ParsedExternalList

private object IosUnsupportedAnimeListFiles : AnimeListFiles {
    override suspend fun parseExternalListUri(uriString: String): ParsedExternalList =
        error("List import is not supported on iOS yet")

    override fun formatExternalList(
        format: ExternalListFormat,
        userName: String,
        entries: List<ExternalListEntry>,
    ): String = ""

    override suspend fun writeExportToUri(uriString: String, content: String) {
        error("List export is not supported on iOS yet")
    }

    override suspend fun saveExportToStorage(
        fileName: String,
        mimeType: String,
        content: String,
    ): String = error("List export is not supported on iOS yet")

    override suspend fun createShareUri(fileName: String, content: String): String =
        error("List export is not supported on iOS yet")
}

val iosLibraryDataModule = module {
    includes(featureLibraryCommonDataModule)
    single<AnimeListFiles> { IosUnsupportedAnimeListFiles }
}
