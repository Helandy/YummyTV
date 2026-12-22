package su.afk.yummy.tv.feature.videodownload

import su.afk.yummy.tv.domain.videodownload.model.DownloadTask

data class DownloadQueueState(
    val link: String = "",
    val tasks: List<DownloadTask> = emptyList(),
    val pendingDelete: DownloadTask? = null,
    val exporting: Boolean = false,
    val repeatExport: Boolean = false,
    val exported: Int? = null,
    val exportTotal: Int = 0,
    val exportFailed: Boolean = false,
)

sealed interface DownloadQueueEvent {
    data class LinkChanged(val value: String) : DownloadQueueEvent
    data class ExportSelected(val ids: List<Long>, val path: String) : DownloadQueueEvent
    data object RepeatExport : DownloadQueueEvent
    data object DismissExport : DownloadQueueEvent
    data object CancelExport : DownloadQueueEvent
    data object WatchLaterSelected : DownloadQueueEvent
    data class DetailsSelected(val animeId: Int) : DownloadQueueEvent
    data object EnqueueClicked : DownloadQueueEvent
    data object PickLocalFileClicked : DownloadQueueEvent
    data class LocalFilePicked(val uri: String) : DownloadQueueEvent
    data object PauseAll : DownloadQueueEvent
    data object ResumeAll : DownloadQueueEvent
    data class PauseClicked(val id: Long) : DownloadQueueEvent
    data class ResumeClicked(val id: Long) : DownloadQueueEvent
    data class OpenClicked(val id: Long) : DownloadQueueEvent
    data class RequestDeleteClicked(val id: Long) : DownloadQueueEvent
    data object ConfirmDeleteClicked : DownloadQueueEvent
    data object DismissDeleteClicked : DownloadQueueEvent
}

sealed interface DownloadQueueEffect {
    data object PickLocalFile : DownloadQueueEffect
}
