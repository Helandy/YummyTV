package su.afk.yummy.tv.feature.settings.handler

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.featuretoggle.api.VersionSupportChecker
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.domain.update.usecase.CheckAppUpdateUseCase
import su.afk.yummy.tv.domain.update.usecase.GetAppReleaseHistoryUseCase
import su.afk.yummy.tv.feature.settings.SettingsAnalytics
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.model.ReleaseNotesStatus
import su.afk.yummy.tv.feature.settings.model.UpdateCheckStatus
import su.afk.yummy.tv.feature.update.navigator.UpdateDestination

/**
 * Управляет ручной проверкой обновлений, переключением бета-канала и загрузкой истории релизов.
 */
internal class SettingsUpdatesHandler(
    private val scope: CoroutineScope,
    private val nav: INavigationManager,
    private val settingsStore: SettingsStore,
    private val analytics: SettingsAnalytics,
    private val checkAppUpdate: CheckAppUpdateUseCase,
    private val versionSupportChecker: VersionSupportChecker,
    private val getAppReleaseHistory: GetAppReleaseHistoryUseCase,
    private val versionName: String,
    private val currentState: () -> SettingsState.State,
    private val updateState: (SettingsState.State.() -> SettingsState.State) -> Unit,
) {
    private var updateCheckJob: Job? = null
    private var releaseNotesJob: Job? = null

    // Ручная проверка сразу открывает диалог, включая прогресс уже запущенной загрузки.
    fun checkForUpdates() {
        if (updateCheckJob?.isActive == true) return
        updateState { copy(updateCheck = UpdateCheckStatus.Checking) }
        updateCheckJob = scope.launch {
            val required = !versionSupportChecker.isCurrentVersionSupported()
            val result = runSuspendCatching {
                checkAppUpdate(settingsStore.betaUpdatesEnabled.first(), required, manual = true)
            }
            val release = result.getOrNull()
            val status = when {
                result.isFailure -> UpdateCheckStatus.Error
                release == null -> UpdateCheckStatus.Current
                else -> UpdateCheckStatus.Idle
            }
            updateState { copy(updateCheck = status) }
            if (release != null) {
                val destination = UpdateDestination(
                    version = release.version,
                    apkUrl = release.apkUrl,
                    changelog = release.changelog,
                    required = required,
                    updatesCount = release.updatesCount,
                    isPrerelease = release.isPrerelease,
                )
                if (required) nav.replace(destination) else nav.navigate(destination)
            }
        }
    }

    // При повторном открытии сохраняем список, следующую страницу запрашиваем только по кнопке.
    fun loadReleaseNotes(more: Boolean = false) {
        val status = currentState().releaseNotes
        val loaded = status as? ReleaseNotesStatus.Loaded
        if (status == ReleaseNotesStatus.Loading || loaded?.loadingMore == true) return
        if (!more && loaded != null) return
        val page = if (more) loaded?.nextPage ?: return else 1
        updateState {
            copy(releaseNotes = loaded?.copy(loadingMore = true, loadMoreFailed = false) ?: ReleaseNotesStatus.Loading)
        }
        releaseNotesJob = scope.launch {
            val result = ReleaseHistoryHandler(getAppReleaseHistory).load(versionName, loaded, page) {
                settingsStore.betaUpdatesEnabled.first()
            }
            updateState { copy(releaseNotes = result) }
        }
    }

    fun toggleBetaUpdates() {
        scope.launch {
            val enabled = !currentState().betaUpdatesEnabled
            analytics.eventBetaUpdatesToggled(enabled)
            updateCheckJob?.cancel()
            updateState { copy(updateCheck = UpdateCheckStatus.Idle) }
            settingsStore.setBetaUpdatesEnabled(enabled)
            runSuspendCatching { checkAppUpdate.resetChannel() }.getOrNull()
            // История зависит от бета-канала — при следующем открытии загрузим заново.
            releaseNotesJob?.cancel()
            updateState { copy(releaseNotes = ReleaseNotesStatus.Idle) }
        }
    }
}
