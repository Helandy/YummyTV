package su.afk.yummy.tv.data.videodownload.repository

internal interface VideoWorkScheduler {
    fun scheduleDownload(
        id: Long,
        replace: Boolean,
        forceStreamRefresh: Boolean,
        unmetered: Boolean,
    )
    fun scheduleExport(
        id: Long,
        uri: String,
    )
    suspend fun cancel(name: String)
    suspend fun isActive(name: String): Boolean
}
