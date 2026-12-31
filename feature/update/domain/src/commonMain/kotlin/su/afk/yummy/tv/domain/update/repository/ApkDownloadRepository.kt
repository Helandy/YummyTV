package su.afk.yummy.tv.domain.update.repository

interface ApkDownloadRepository {
    suspend fun download(
        url: String,
        onProgress: suspend (Float) -> Unit,
    ): String
}
