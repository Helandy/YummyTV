package su.afk.yummy.tv.feature.settings.handler

import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.analytics.api.AnalyticsDeviceIdProvider
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.utils.system.CacheStorageReport
import su.afk.yummy.tv.domain.videodownload.usecase.SelectVideoExportDestinationUseCase
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.utils.groupedByThree

/**
 * Управляет хранилищем кэша, очисткой гостевых данных, выбором папки экспорта и диагностическими логами.
 */
internal class SettingsStorageHandler(
    private val scope: CoroutineScope,
    private val inspectStorage: suspend () -> CacheStorageReport,
    private val purgeCaches: suspend () -> Unit,
    private val clearImages: suspend () -> Unit,
    private val shareDump: suspend () -> String,
    private val saveDump: suspend () -> String,
    private val analyticsDeviceIdProvider: AnalyticsDeviceIdProvider,
    private val selectVideoExportDestination: SelectVideoExportDestinationUseCase,
    private val hasGuestData: suspend () -> Boolean,
    private val clearGuestData: suspend () -> Unit,
    private val currentState: () -> SettingsState.State,
    private val updateState: (SettingsState.State.() -> SettingsState.State) -> Unit,
    private val emitEffect: (SettingsState.Effect) -> Unit,
) {
    fun loadAnalyticsDeviceId() {
        scope.launch {
            val deviceId = runSuspendCatching { analyticsDeviceIdProvider.deviceId() }
                .getOrNull()
                ?.takeIf { it.isNotBlank() }
                ?: return@launch
            updateState { copy(analyticsDeviceId = deviceId.groupedByThree()) }
        }
    }

    fun loadCacheStorage() {
        updateState { copy(isCacheStorageLoading = true) }
        scope.launch {
            val report = runSuspendCatching { inspectStorage() }.getOrNull()
            updateState {
                copy(
                    isCacheStorageLoading = false,
                    cacheStorageEntries = report?.entries?.toImmutableList() ?: cacheStorageEntries,
                    cacheStorageTotalBytes = report?.totalBytes ?: cacheStorageTotalBytes,
                )
            }
        }
    }

    fun clearCache() {
        if (currentState().isCacheClearing) return
        updateState { copy(isCacheClearing = true) }
        scope.launch {
            val results = listOf(
                runSuspendCatching { purgeCaches() },
                runSuspendCatching { clearImages() },
            )
            updateState { copy(isCacheClearing = false) }
            emitEffect(
                if (results.all { it.isSuccess }) {
                    SettingsState.Effect.CacheCleared
                } else {
                    SettingsState.Effect.CacheClearFailed
                },
            )
            loadCacheStorage()
        }
    }

    fun requestClearGuestData() {
        if (!currentState().isYaniSignedIn || currentState().isGuestDataClearing) return
        scope.launch {
            val hasData = runSuspendCatching { hasGuestData() }
                .onFailure { emitEffect(SettingsState.Effect.GuestDataClearFailed) }
                .getOrNull() ?: return@launch
            if (!hasData) {
                emitEffect(SettingsState.Effect.GuestDataAlreadyEmpty)
            } else {
                updateState { copy(isGuestDataClearConfirmVisible = true) }
            }
        }
    }

    fun confirmClearGuestData() {
        if (!currentState().isYaniSignedIn || currentState().isGuestDataClearing) return
        updateState {
            copy(
                isGuestDataClearConfirmVisible = false,
                isGuestDataClearing = true,
            )
        }
        scope.launch {
            val result = runSuspendCatching { clearGuestData() }
            updateState { copy(isGuestDataClearing = false) }
            emitEffect(
                if (result.isSuccess) {
                    SettingsState.Effect.GuestDataCleared
                } else {
                    SettingsState.Effect.GuestDataClearFailed
                },
            )
        }
    }

    fun onVideoExportDirectoryGranted(uri: String) {
        scope.launch {
            runSuspendCatching { selectVideoExportDestination(uri) }
                .onFailure {
                    emitEffect(SettingsState.Effect.VideoExportDirectorySelectionFailed)
                }
        }
    }

    fun shareLogs() {
        scope.launch {
            runSuspendCatching { shareDump() }
                .onSuccess { emitEffect(SettingsState.Effect.ShareLogs(it)) }
                .onFailure { emitEffect(SettingsState.Effect.LogsFailed) }
        }
    }

    fun saveLogs() {
        scope.launch {
            runSuspendCatching { saveDump() }
                .onSuccess { emitEffect(SettingsState.Effect.LogsSaved(it)) }
                .onFailure { emitEffect(SettingsState.Effect.LogsFailed) }
        }
    }
}
