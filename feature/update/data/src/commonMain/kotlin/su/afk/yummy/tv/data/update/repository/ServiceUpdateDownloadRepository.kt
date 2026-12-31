package su.afk.yummy.tv.data.update.repository

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import su.afk.yummy.tv.data.update.service.UpdateDownloadStateHolder
import su.afk.yummy.tv.domain.update.model.UpdateDownloadState
import su.afk.yummy.tv.domain.update.repository.UpdateDownloadRepository

internal class ServiceUpdateDownloadRepository(
    private val stateHolder: UpdateDownloadStateHolder,
    private val startService: (String) -> Unit,
    private val download: suspend (String) -> Unit,
) : UpdateDownloadRepository {
    private val fallbackScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val fallback = MutableStateFlow<Fallback?>(null)

    override fun start(url: String) {
        runCatching { startService(url) }.onFailure { downloadWithoutService(url) }
    }

    override fun observe(url: String): Flow<UpdateDownloadState> = stateHolder.observe(url)

    // При отказе системы запускаем одну загрузку в процессе приложения.
    private fun downloadWithoutService(url: String) {
        while (true) {
            val current = fallback.value
            if (current?.url == url && !current.job.isCompleted && !current.job.isCancelled) return
            val job = fallbackScope.launch(start = CoroutineStart.LAZY) { download(url) }
            if (fallback.compareAndSet(current, Fallback(url, job))) {
                current?.job?.cancel()
                job.start()
                return
            }
            job.cancel()
        }
    }

    private class Fallback(
        val url: String,
        val job: Job,
    )
}
