package su.afk.yummy.tv.domain.videodownload.repository

import kotlinx.coroutines.flow.StateFlow
import su.afk.yummy.tv.domain.videodownload.model.DownloadTask

/** Очередь файлов Desktop. Загрузки продолжаются после закрытия экрана. */
interface DesktopDownloadRepository {
    val tasks: StateFlow<List<DownloadTask>>
    fun enqueue(
        title: String,
        url: String,
        animeId: Int = 0,
        episode: String = "",
        dubbing: String = "",
        maxHeight: Int? = null,
        videoId: Int? = null,
        playerName: String = "",
    )
    suspend fun heights(link: String): List<Int> = emptyList()
    fun resume(id: Long)
    fun pause(id: Long)
    fun delete(id: Long)
    fun open(id: Long): String?
}
