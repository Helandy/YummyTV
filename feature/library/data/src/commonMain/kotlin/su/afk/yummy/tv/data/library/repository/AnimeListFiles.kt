package su.afk.yummy.tv.data.library.repository

import su.afk.yummy.tv.domain.library.model.ExternalListEntry
import su.afk.yummy.tv.domain.library.model.ExternalListFormat
import su.afk.yummy.tv.domain.library.model.ParsedExternalList

interface AnimeListFiles {
    suspend fun parseExternalListUri(uriString: String): ParsedExternalList
    fun formatExternalList(
        format: ExternalListFormat,
        userName: String,
        entries: List<ExternalListEntry>,
    ): String
    suspend fun writeExportToUri(
        uriString: String,
        content: String,
    )
    suspend fun saveExportToStorage(
        fileName: String,
        mimeType: String,
        content: String,
    ): String
    suspend fun createShareUri(
        fileName: String,
        content: String,
    ): String
}
