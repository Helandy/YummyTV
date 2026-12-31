package su.afk.yummy.tv.data.videodownload.repository

internal interface VideoExportFiles {
    fun select(
        uri: String,
        previousUri: String,
    ): String
    fun fallbackName(uri: String): String
    suspend fun isDestinationWritable(uri: String): Boolean
    suspend fun exportedFileExists(uri: String): Boolean
}
