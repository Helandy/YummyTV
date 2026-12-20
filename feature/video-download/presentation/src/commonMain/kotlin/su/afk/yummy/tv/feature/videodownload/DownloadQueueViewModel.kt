package su.afk.yummy.tv.feature.videodownload

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.domain.videodownload.model.DownloadStatus
import su.afk.yummy.tv.domain.videodownload.model.DownloadTask
import su.afk.yummy.tv.domain.videodownload.model.queueStatus
import su.afk.yummy.tv.domain.videodownload.repository.DownloadQueueRepository
import su.afk.yummy.tv.feature.videodownload.handler.DownloadQueueHandler

/** Очередь привязана к области экрана, сама загрузка выполняется платформенным сервисом. */
class DownloadQueueViewModel(
    repository: DownloadQueueRepository,
    private val tasks: StateFlow<List<DownloadTask>>,
    private val enqueue: (name: String, url: String) -> Unit,
    private val open: (id: Long) -> String?,
    private val openMedia: (String) -> Unit,
    private val openDetails: (Int) -> Unit,
    private val openLater: () -> Unit,
    private val export: suspend (List<Long>, String, Boolean) -> Int,
    scope: CoroutineScope? = null,
) : ViewModel() {
    private var exportJob: Job? = null
    private var retry: Pair<List<Long>, String>? = null
    private val activeScope: CoroutineScope = scope ?: viewModelScope
    private val queue = DownloadQueueHandler(repository, activeScope, DownloadTask::id)

    private val link = MutableStateFlow("")
    private val _state = MutableStateFlow(DownloadQueueState())
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<DownloadQueueEffect>(extraBufferCapacity = 4)
    val effect = _effect.asSharedFlow()

    init {
        combine(link, tasks, queue.pendingDelete) { url, list, deleting ->
            DownloadQueueState(link = url, tasks = list, pendingDelete = deleting)
        }.onEach { next ->
            _state.update { it.copy(link = next.link, tasks = next.tasks, pendingDelete = next.pendingDelete) }
        }.launchIn(activeScope)
    }

    fun onEvent(event: DownloadQueueEvent) {
        val items = tasks.value
        fun key(value: Long) = value.takeIf { items.any { item -> item.id == value } }
        when (event) {
            is DownloadQueueEvent.DetailsSelected -> openDetails(event.animeId)
            DownloadQueueEvent.WatchLaterSelected -> openLater()
            is DownloadQueueEvent.ExportSelected -> {
                val keys = items.map(DownloadTask::id).toSet()
                exportFiles(event.ids.distinct().filter { it in keys }, event.path, false)
            }
            DownloadQueueEvent.CancelExport -> exportJob?.cancel()
            DownloadQueueEvent.DismissExport -> {
                retry = null
                _state.update { it.copy(repeatExport = false) }
            }
            DownloadQueueEvent.RepeatExport -> retry?.let { (ids, path) -> exportFiles(ids, path, true) }
            is DownloadQueueEvent.LinkChanged -> link.value = event.value
            DownloadQueueEvent.EnqueueClicked -> {
                val url = link.value
                if (url.isNotBlank()) {
                    val name = url.substringBefore('?').substringBefore('#').substringAfterLast('/').ifBlank { "MP4" }
                    enqueue(name, url)
                    link.value = ""
                }
            }

            DownloadQueueEvent.PickLocalFileClicked -> _effect.tryEmit(DownloadQueueEffect.PickLocalFile)
            is DownloadQueueEvent.LocalFilePicked -> openMedia(event.uri)
            DownloadQueueEvent.PauseAll -> items.filter { it.queueStatus.canPause }.forEach { queue.pause(it.id) }
            DownloadQueueEvent.ResumeAll -> items.filter { it.status == DownloadStatus.Paused }.forEach { queue.resume(it.id) }
            is DownloadQueueEvent.PauseClicked -> key(event.id)?.let(queue::pause)
            is DownloadQueueEvent.ResumeClicked -> key(event.id)?.let(queue::resume)
            is DownloadQueueEvent.OpenClicked -> {
                key(event.id)?.let { open(it) }?.let(openMedia)
            }

            is DownloadQueueEvent.RequestDeleteClicked -> key(event.id)?.let { queue.requestDelete(items, it) }
            DownloadQueueEvent.ConfirmDeleteClicked -> queue.confirmDelete(items)
            DownloadQueueEvent.DismissDeleteClicked -> queue.dismissDelete()
        }
    }

    private fun exportFiles(ids: List<Long>, path: String, anotherCopy: Boolean) {
        if (ids.isEmpty() || path.isBlank() || exportJob?.isCompleted == false) return
        retry = null
        exportJob = activeScope.launch {
            _state.update {
                it.copy(exporting = true, repeatExport = false, exported = null, exportTotal = ids.size, exportFailed = false)
            }
            try {
                runSuspendCatching {
                    if (anotherCopy) {
                        export(ids, path, true)
                    } else {
                        val skipped = ids.filter { export(listOf(it), path, false) == 0 }
                        if (skipped.isNotEmpty()) retry = skipped to path
                        ids.size - skipped.size
                    }
                }.onSuccess { count ->
                    _state.update { it.copy(exported = count, repeatExport = retry != null) }
                }.onFailure {
                    _state.update { it.copy(exportFailed = true) }
                }
            } finally {
                _state.update { it.copy(exporting = false) }
            }
        }
    }
}
