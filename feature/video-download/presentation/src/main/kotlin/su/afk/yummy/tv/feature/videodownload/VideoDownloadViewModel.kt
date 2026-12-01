package su.afk.yummy.tv.feature.videodownload

import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.minus
import kotlinx.collections.immutable.plus
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toPersistentSet
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.network.connectivity.NetworkConnectivityMonitor
import su.afk.yummy.tv.core.preferences.settings.AppLifecycleSettingsStore
import su.afk.yummy.tv.core.preferences.settings.VideoDownloadSettingsStore
import su.afk.yummy.tv.domain.player.usecase.ObserveWatchProgressUseCase
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadItem
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadStatus
import su.afk.yummy.tv.domain.videodownload.model.VideoExportStatus
import su.afk.yummy.tv.domain.videodownload.usecase.CancelOrDeleteVideoDownloadUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.CancelVideoExportUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.CheckExportedFileExistsUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.ClearVideoDownloadErrorUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.ClearVideoExportErrorUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.EnqueueVideoExportUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.ObserveVideoDownloadsUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.ObserveVideoExportDestinationUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.PauseAllVideoDownloadsUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.PauseVideoDownloadUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.RestartVideoDownloadUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.ResumeAllVideoDownloadsUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.SelectVideoExportDestinationUseCase
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.player.IPlayerNavigator
import su.afk.yummy.tv.feature.videodownload.handler.VideoDownloadEpisodeFlagsHandler
import su.afk.yummy.tv.feature.videodownload.mapper.toGroups
import su.afk.yummy.tv.feature.videodownload.mapper.toWatchProgressByDownload
import su.afk.yummy.tv.feature.videodownload.utils.isActive
import su.afk.yummy.tv.feature.watchlater.IWatchLaterNavigator
import javax.inject.Inject

@HiltViewModel
class VideoDownloadViewModel @Inject constructor(
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val nav: INavigationManager,
    private val appLifecycleSettingsStore: AppLifecycleSettingsStore,
    private val observeVideoDownloads: ObserveVideoDownloadsUseCase,
    private val observeWatchProgress: ObserveWatchProgressUseCase,
    private val cancelOrDeleteVideoDownload: CancelOrDeleteVideoDownloadUseCase,
    private val pauseVideoDownload: PauseVideoDownloadUseCase,
    private val pauseAllVideoDownloads: PauseAllVideoDownloadsUseCase,
    private val resumeAllVideoDownloads: ResumeAllVideoDownloadsUseCase,
    private val videoDownloadSettingsStore: VideoDownloadSettingsStore,
    private val networkConnectivityMonitor: NetworkConnectivityMonitor,
    private val restartVideoDownload: RestartVideoDownloadUseCase,
    private val observeExportDestination: ObserveVideoExportDestinationUseCase,
    private val selectExportDestination: SelectVideoExportDestinationUseCase,
    private val enqueueVideoExport: EnqueueVideoExportUseCase,
    private val cancelVideoExport: CancelVideoExportUseCase,
    private val clearVideoExportError: ClearVideoExportErrorUseCase,
    private val clearVideoDownloadError: ClearVideoDownloadErrorUseCase,
    private val checkExportedFileExists: CheckExportedFileExistsUseCase,
    private val playerNavigator: IPlayerNavigator,
    private val detailsNavigator: IDetailsNavigator,
    private val watchLaterNavigator: IWatchLaterNavigator,
    private val episodeFlagsHandler: VideoDownloadEpisodeFlagsHandler,
) : BaseViewModel<VideoDownloadState.State, VideoDownloadState.Event, VideoDownloadState.Effect>() {
    private var pendingExportIds: List<Long> = emptyList()
    private val animeIds = MutableStateFlow<Set<Int>>(emptySet())

    init {
        appLifecycleSettingsStore.notificationPermissionRequested
            .onEach { requested -> setState { copy(notificationPermissionRequested = requested) } }
            .launchIn(viewModelScope)
        videoDownloadSettingsStore.videoDownloadWifiOnly
            .onEach { wifiOnly -> setState { copy(wifiOnly = wifiOnly) } }
            .launchIn(viewModelScope)
        networkConnectivityMonitor.isUnmetered
            .onEach { unmetered -> setState { copy(unmeteredNetwork = unmetered) } }
            .launchIn(viewModelScope)
        combine(observeVideoDownloads(), observeWatchProgress()) { items, progress ->
            items to items.toWatchProgressByDownload(progress)
        }
            .onEach { (items, watchProgress) ->
                setState {
                    val groups = items.toGroups()
                    animeIds.value = groups.filter { it.animeId > 0 }.mapTo(HashSet()) { it.animeId }
                    // Раскрытость живёт по ключу: исчезнувшие сериалы из набора выкидываем.
                    val liveKeys = groups.mapTo(HashSet()) { it.key }
                    copy(
                        items = items.toImmutableList(),
                        groups = groups,
                        watchProgress = watchProgress,
                        expandedGroupKeys = expandedGroupKeys.filter { it in liveKeys }.toPersistentSet(),
                    )
                }
            }
            .launchIn(viewModelScope)
        episodeFlagsHandler.observe(animeIds)
            .onEach { flags -> setState { copy(episodeFlags = flags) } }
            .launchIn(viewModelScope)
        observeExportDestination()
            .onEach { destination -> setState { copy(exportDestination = destination) } }
            .launchIn(viewModelScope)
    }

    override fun createInitialState() = VideoDownloadState.State()

    override fun onEvent(event: VideoDownloadState.Event) {
        when (event) {
            VideoDownloadState.Event.NotificationPermissionRequested -> viewModelScope.launch {
                appLifecycleSettingsStore.markNotificationPermissionRequested()
            }

            VideoDownloadState.Event.BackSelected -> nav.back()
            VideoDownloadState.Event.WatchLaterSelected -> nav.navigate(watchLaterNavigator.getWatchLaterDest())
            is VideoDownloadState.Event.GroupToggled -> setState {
                copy(
                    expandedGroupKeys = if (event.key in expandedGroupKeys) {
                        expandedGroupKeys - event.key
                    } else {
                        expandedGroupKeys + event.key
                    },
                )
            }

            is VideoDownloadState.Event.ItemSelected -> {
                nav.navigate(playerNavigator.getDownloadedPlayerDest(event.id))
            }

            is VideoDownloadState.Event.DetailsSelected -> {
                if (event.animeId > 0) {
                    nav.navigate(detailsNavigator.getDetailsDest(event.animeId))
                }
            }

            is VideoDownloadState.Event.DeleteSelected -> {
                setState {
                    copy(pendingDeleteItem = items.firstOrNull { it.id == event.id })
                }
            }

            VideoDownloadState.Event.DeleteConfirmed -> {
                val downloadId = currentState.pendingDeleteItem?.id ?: return
                setState { copy(pendingDeleteItem = null) }
                viewModelScope.launch {
                    cancelOrDeleteVideoDownload(downloadId)
                }
            }

            VideoDownloadState.Event.DeleteDismissed ->
                setState { copy(pendingDeleteItem = null) }

            is VideoDownloadState.Event.PauseSelected -> {
                viewModelScope.launch {
                    pauseVideoDownload(event.id)
                }
            }

            VideoDownloadState.Event.PauseAllSelected -> {
                viewModelScope.launch { pauseAllVideoDownloads() }
            }

            VideoDownloadState.Event.ResumeAllSelected -> {
                viewModelScope.launch { resumeAllVideoDownloads() }
            }

            is VideoDownloadState.Event.ResumeSelected -> {
                viewModelScope.launch {
                    restartDownload(event.id)
                }
            }

            is VideoDownloadState.Event.RestartSelected -> {
                viewModelScope.launch {
                    restartDownload(event.id)
                }
            }

            is VideoDownloadState.Event.ExportSelected -> {
                viewModelScope.launch {
                    val item = currentState.items.firstOrNull { it.id == event.id }
                    if (item != null && isAlreadyExportedToCurrentDestination(item)) {
                        setState { copy(pendingReExportItem = item) }
                    } else {
                        requestExport(listOf(event.id))
                    }
                }
            }

            VideoDownloadState.Event.ReExportConfirmed -> {
                val id = currentState.pendingReExportItem?.id ?: return
                setState { copy(pendingReExportItem = null) }
                requestExport(listOf(id))
            }

            VideoDownloadState.Event.ReExportDismissed ->
                setState { copy(pendingReExportItem = null) }

            VideoDownloadState.Event.ExportAllSelected -> {
                val ids = exportableIds()
                if (ids.isNotEmpty()) {
                    pendingExportIds = ids
                    setState { copy(pendingBulkExportCount = ids.size) }
                }
            }

            VideoDownloadState.Event.ExportAllConfirmed -> {
                setState { copy(pendingBulkExportCount = 0) }
                startPendingExport()
            }

            VideoDownloadState.Event.ExportAllDismissed -> {
                pendingExportIds = emptyList()
                setState { copy(pendingBulkExportCount = 0) }
            }

            is VideoDownloadState.Event.ExportDirectoryGranted -> {
                viewModelScope.launch {
                    runSuspendCatching { selectExportDestination(event.uri) }
                        .onSuccess { destination ->
                            if (pendingExportIds.isNotEmpty()) {
                                enqueueVideoExport(pendingExportIds, destination)
                                pendingExportIds = emptyList()
                            }
                        }
                        .onFailure {
                            setEffect(VideoDownloadState.Effect.ExportDirectorySelectionFailed)
                        }
                }
            }

            is VideoDownloadState.Event.CancelExportSelected -> {
                viewModelScope.launch { cancelVideoExport(event.id) }
            }

            is VideoDownloadState.Event.DismissErrorSelected -> {
                val item = currentState.items.firstOrNull { it.id == event.id } ?: return
                viewModelScope.launch {
                    when {
                        item.status == VideoDownloadStatus.Downloaded &&
                            item.exportStatus == VideoExportStatus.Failed ->
                            clearVideoExportError(item.id)

                        item.status == VideoDownloadStatus.Failed ->
                            clearVideoDownloadError(item.id)
                    }
                }
            }
        }
    }

    /** Серия уже лежит в текущей папке экспорта — переспрашиваем, прежде чем гонять всё заново. */
    private suspend fun isAlreadyExportedToCurrentDestination(item: VideoDownloadItem): Boolean {
        val destinationUri = currentState.exportDestination?.uri ?: return false
        if (item.exportStatus != VideoExportStatus.Exported) return false
        if (item.exportDirectoryUri != destinationUri) return false
        return checkExportedFileExists(item.exportedFileUri)
    }

    private fun requestExport(ids: List<Long>) {
        pendingExportIds = ids
        startPendingExport()
    }

    private fun startPendingExport() {
        val ids = pendingExportIds
        if (ids.isEmpty()) return
        val destination = currentState.exportDestination
        if (destination == null) {
            setEffect(VideoDownloadState.Effect.OpenExportDirectoryPicker)
            return
        }
        pendingExportIds = emptyList()
        viewModelScope.launch { enqueueVideoExport(ids, destination) }
    }

    private fun exportableIds(): List<Long> {
        val destinationUri = currentState.exportDestination?.uri
        return currentState.items
            .filter { item ->
                item.status == VideoDownloadStatus.Downloaded &&
                    !item.exportStatus.isActive &&
                    !(
                        item.exportStatus == VideoExportStatus.Exported &&
                            item.exportDirectoryUri == destinationUri
                        )
            }
            .map { it.id }
    }

    private suspend fun restartDownload(id: Long) {
        restartVideoDownload(id)
    }
}
