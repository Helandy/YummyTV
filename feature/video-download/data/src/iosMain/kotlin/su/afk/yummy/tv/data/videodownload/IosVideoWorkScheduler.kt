package su.afk.yummy.tv.data.videodownload

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import su.afk.yummy.tv.data.videodownload.repository.DefaultVideoDownloadExportRepository
import su.afk.yummy.tv.data.videodownload.repository.DefaultVideoDownloadRepository
import su.afk.yummy.tv.data.videodownload.repository.VideoWorkScheduler

internal class IosVideoWorkScheduler(
    private val scope: CoroutineScope,
    private val downloadExecutor: IosVideoDownloadExecutor,
    private val exportExecutor: IosVideoExportExecutor,
) : VideoWorkScheduler {
    private val mutex = Mutex()
    private val jobs = mutableMapOf<String, Job>()

    var onDownloadCompleted: (suspend (Long) -> Unit)? = null

    override fun scheduleDownload(
        id: Long,
        replace: Boolean,
        forceStreamRefresh: Boolean,
        unmetered: Boolean,
    ) {
        val name = DefaultVideoDownloadRepository.uniqueWorkName(id)
        scope.launch {
            mutex.withLock {
                val existing = jobs[name]
                if (existing != null && existing.isActive) {
                    if (!replace) return@withLock
                    existing.cancel()
                }
                val job = scope.launch {
                    try {
                        val succeeded = downloadExecutor.execute(id = id, unmetered = unmetered)
                        if (succeeded) {
                            onDownloadCompleted?.invoke(id)
                        }
                    } finally {
                        mutex.withLock {
                            if (jobs[name] === coroutineContext[Job]) {
                                jobs.remove(name)
                            }
                        }
                    }
                }
                jobs[name] = job
            }
        }
    }

    override fun scheduleExport(
        id: Long,
        uri: String,
    ) {
        val name = DefaultVideoDownloadExportRepository.uniqueWorkName(id)
        scope.launch {
            mutex.withLock {
                jobs[name]?.cancel()
                val job = scope.launch {
                    try {
                        exportExecutor.execute(downloadId = id, destinationDirUri = uri)
                    } finally {
                        mutex.withLock {
                            if (jobs[name] === coroutineContext[Job]) {
                                jobs.remove(name)
                            }
                        }
                    }
                }
                jobs[name] = job
            }
        }
    }

    override suspend fun cancel(name: String) {
        val job = mutex.withLock { jobs.remove(name) }
        job?.cancel()
    }

    override suspend fun isActive(name: String): Boolean = mutex.withLock { jobs[name]?.isActive == true }
}
