package su.afk.yummy.tv.domain.videodownload.repository

import kotlinx.coroutines.flow.StateFlow
import su.afk.yummy.tv.domain.videodownload.model.DownloadTask

/** Очередь файлов Desktop. Загрузки продолжаются после закрытия экрана. */
interface DesktopDownloadRepository {
    val tasks: StateFlow<List<DownloadTask>>
    fun enqueue(title: String, url: String, animeId: Int = 0, episode: String = "", dubbing: String = "", maxHeight: Int? = null)
    suspend fun heights(link: String): List<Int> = emptyList()
    fun resume(id: String)
    fun pause(id: String)
    fun delete(id: String)
    fun open(id: String): String?
}
