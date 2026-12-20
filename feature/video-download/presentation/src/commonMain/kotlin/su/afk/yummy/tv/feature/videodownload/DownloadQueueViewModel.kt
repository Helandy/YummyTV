package su.afk.yummy.tv.feature.videodownload

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import su.afk.yummy.tv.domain.videodownload.repository.DownloadQueueRepository

/** Очередь привязана к области экрана, сама загрузка выполняется платформенным сервисом. */
class DownloadQueueViewModel<Id : Any, Item : Any>(
    private val repository: DownloadQueueRepository<Id>,
    scope: CoroutineScope? = null,
    private val idOf: (Item) -> Id,
    private val onPendingChanged: (Item?) -> Unit = {},
    private val tasks: StateFlow<List<Item>>? = null,
    private val enqueue: ((name: String, url: String) -> Unit)? = null,
    private val open: ((id: Id) -> String?)? = null,
    private val export: (suspend (List<Id>, String, Boolean) -> Int)? = null,
) : ViewModel() {
    suspend fun exportDownloads(ids: List<Id>, path: String, anotherCopy: Boolean = false): Int =
        requireNotNull(export)(ids, path, anotherCopy)

    private val activeScope: CoroutineScope = scope ?: viewModelScope
    private val pending = MutableStateFlow<Item?>(null)
    val pendingDelete = pending.asStateFlow()

    private val link = MutableStateFlow("")
    private val _state = MutableStateFlow(DownloadQueueState<Item>())
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<DownloadQueueEffect>(extraBufferCapacity = 4)
    val effect = _effect.asSharedFlow()

    init {
        if (tasks != null) {
            combine(link, tasks, pending) { url, list, deleting ->
                DownloadQueueState(link = url, tasks = list, pendingDelete = deleting)
            }.onEach { _state.value = it }.launchIn(activeScope)
        }
    }

    fun onEvent(event: DownloadQueueEvent) {
        val items = tasks?.value.orEmpty()
        fun key(value: String): Id? = items.firstOrNull { idOf(it).toString() == value }?.let(idOf)
        when (event) {
            is DownloadQueueEvent.LinkChanged -> link.value = event.value
            DownloadQueueEvent.EnqueueClicked -> {
                val url = link.value
                if (url.isNotBlank()) {
                    val name = url.substringBefore('?').substringBefore('#').substringAfterLast('/').ifBlank { "MP4" }
                    enqueue?.invoke(name, url)
                    link.value = ""
                }
            }

            DownloadQueueEvent.PickLocalFileClicked -> _effect.tryEmit(DownloadQueueEffect.PickLocalFile)
            is DownloadQueueEvent.LocalFilePicked -> _effect.tryEmit(DownloadQueueEffect.OpenMedia(event.uri))
            is DownloadQueueEvent.PauseClicked -> key(event.id)?.let(::pause)
            is DownloadQueueEvent.ResumeClicked -> key(event.id)?.let(::resume)
            is DownloadQueueEvent.OpenClicked -> {
                key(event.id)?.let { open?.invoke(it) }?.let { _effect.tryEmit(DownloadQueueEffect.OpenMedia(it)) }
            }

            is DownloadQueueEvent.RequestDeleteClicked -> key(event.id)?.let { requestDelete(items, it) }
            DownloadQueueEvent.ConfirmDeleteClicked -> confirmDelete(items)
            DownloadQueueEvent.DismissDeleteClicked -> dismissDelete()
        }
    }

    fun requestDelete(items: List<Item>, id: Id) {
        pending.value = items.firstOrNull { idOf(it) == id }
        onPendingChanged(pending.value)
    }

    fun dismissDelete() {
        pending.value = null
        onPendingChanged(null)
    }

    fun confirmDelete(items: List<Item>) {
        val id = pending.value?.let(idOf) ?: return
        dismissDelete()
        if (items.any { idOf(it) == id }) activeScope.launch { repository.delete(id) }
    }

    fun pause(id: Id) {
        activeScope.launch { repository.pause(id) }
    }

    fun resume(id: Id) {
        activeScope.launch { repository.resume(id) }
    }
}
