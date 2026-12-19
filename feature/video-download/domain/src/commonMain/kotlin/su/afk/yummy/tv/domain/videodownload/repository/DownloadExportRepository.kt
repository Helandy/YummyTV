package su.afk.yummy.tv.domain.videodownload.repository

interface DownloadExportRepository {
    suspend fun export(ids: List<String>, directory: String, anotherCopy: Boolean = false): Int
}
