package su.afk.yummy.tv.feature.videodownload.handler

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import su.afk.yummy.tv.domain.videodownload.repository.DownloadQueueRepository

internal class DownloadQueueHandler<Item : Any>(
    private val repository: DownloadQueueRepository,
    private val activeScope: CoroutineScope,
    private val idOf: (Item) -> Long,
    private val onPendingChanged: (Item?) -> Unit = {},
) {
    private val pending = MutableStateFlow<Item?>(null)
    val pendingDelete = pending.asStateFlow()

    fun requestDelete(
        items: List<Item>,
        id: Long,
    ) {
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

    fun pause(id: Long) {
        activeScope.launch { repository.pause(id) }
    }

    fun resume(id: Long) {
        activeScope.launch { repository.resume(id) }
    }
}
