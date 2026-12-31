package su.afk.yummy.tv.feature.update

import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.domain.update.model.UpdateDownloadException
import su.afk.yummy.tv.domain.update.model.UpdateDownloadState
import su.afk.yummy.tv.feature.update.handler.UpdateInstallHandler
import su.afk.yummy.tv.feature.update.handler.UpdateInstallResult
import su.afk.yummy.tv.feature.update.resources.Res
import su.afk.yummy.tv.feature.update.resources.update_error_fallback_message

class UpdateViewModel internal constructor(
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val nav: INavigationManager,
    private val updateInstallHandler: UpdateInstallHandler,
    private val stringProvider: StringProvider,
    private val fileExists: (String) -> Boolean,
    private val analytics: UpdateAnalytics,
) : BaseViewModel<UpdateState.State, UpdateState.Event, UpdateState.Effect>() {

    private var downloadedApk: String? = null
    private var downloadJob: Job? = null
    private var availableStatus: UpdateState.State.Status.Available? = null
    private var userStartedDownload = false
    private var installTriggered = false
    private var updateVersion: String? = null

    override fun createInitialState() = UpdateState.State()

    override fun onEvent(event: UpdateState.Event) {
        when (event) {
            is UpdateState.Event.Init -> initWithUpdateInfo(
                version = event.version,
                apkUrl = event.apkUrl,
                changelog = event.changelog,
                required = event.required,
                updatesCount = event.updatesCount,
                isPrerelease = event.isPrerelease,
            )

            UpdateState.Event.Dismiss -> {
                if (availableStatus?.required == true) return
                downloadJob?.cancel()
                analytics.eventDismiss(currentUpdateVersion())
                setState { copy(status = UpdateState.State.Status.Idle) }
                nav.back()
            }

            is UpdateState.Event.ConfirmUpdate -> {
                if (currentState.status.isBusy()) return
                analytics.eventConfirm(currentUpdateVersion())
                retryInstall(event.apkUrl)
            }

            is UpdateState.Event.RetryUpdate -> {
                analytics.eventRetry(currentUpdateVersion())
                retryInstall(event.apkUrl)
            }
        }
    }

    private fun initWithUpdateInfo(
        version: String,
        apkUrl: String,
        changelog: String,
        required: Boolean,
        updatesCount: Int,
        isPrerelease: Boolean,
    ) {
        if (currentState.status is UpdateState.State.Status.Idle) {
            updateVersion = version
            val available = UpdateState.State.Status.Available(
                version = version,
                changelog = changelog,
                apkUrl = apkUrl,
                required = required,
                updatesCount = updatesCount,
                isPrerelease = isPrerelease,
            )
            availableStatus = available
            setState { copy(status = available) }
            // Загрузка могла начаться раньше (диалог закрыли или приложение свернули) — подхватываем её.
            observeDownload(apkUrl)
        }
    }

    private fun downloadAndInstall(apkUrl: String) {
        userStartedDownload = true
        installTriggered = false
        setState { copy(status = UpdateState.State.Status.Downloading(0f)) }
        updateInstallHandler.startDownload(apkUrl)
    }

    // Одна подписка на весь диалог: повторная подписка при подтверждении может вернуть старый Idle.
    private fun observeDownload(apkUrl: String) {
        downloadJob?.cancel()
        downloadJob = viewModelScope.launch {
            updateInstallHandler.observeDownload(apkUrl).collect { download ->
                when (download) {
                    UpdateDownloadState.Idle -> restoreAvailableIfDownloading()
                    is UpdateDownloadState.Downloading -> setState {
                        copy(status = UpdateState.State.Status.Downloading(download.progress))
                    }

                    is UpdateDownloadState.Downloaded -> if (userStartedDownload) {
                        installDownloaded(download.path, apkUrl)
                    } else {
                        downloadedApk = download.path
                        availableStatus?.let { offer ->
                            setState { copy(status = offer.copy(ready = fileExists(download.path))) }
                        }
                    }
                    is UpdateDownloadState.Failed -> if (userStartedDownload) {
                        updateInstallHandler.reportDownloadError(currentUpdateVersion(), download.message)
                        setUpdateError(UpdateDownloadException(download.message), apkUrl)
                    } else {
                        restoreAvailableIfDownloading()
                    }
                }
            }
        }
    }

    private suspend fun installDownloaded(
        file: String,
        apkUrl: String,
    ) {
        if (installTriggered) return
        if (!fileExists(file)) {
            installTriggered = false
            downloadAndInstall(apkUrl)
            return
        }
        installTriggered = true
        downloadedApk = file
        setState { copy(status = UpdateState.State.Status.Installing) }
        applyInstallResult(updateInstallHandler.install(file, currentUpdateVersion()), apkUrl)
    }

    /** Загрузку отменили извне (из уведомления): возвращаем диалог к предложению обновиться. */
    private fun restoreAvailableIfDownloading() {
        if (currentState.status !is UpdateState.State.Status.Downloading) return
        val available = availableStatus ?: return
        userStartedDownload = false
        setState { copy(status = available) }
    }

    private fun retryInstall(apkUrl: String) {
        if (currentState.status.isBusy()) return
        installTriggered = false
        val file = downloadedApk
        if (file == null || !fileExists(file)) {
            downloadAndInstall(apkUrl)
            return
        }

        installTriggered = true
        viewModelScope.launch {
            setState { copy(status = UpdateState.State.Status.Installing) }
            applyInstallResult(updateInstallHandler.install(file, currentUpdateVersion()), apkUrl)
        }
    }

    private suspend fun applyInstallResult(
        result: UpdateInstallResult,
        apkUrl: String,
    ) {
        when (result) {
            is UpdateInstallResult.Success -> Unit
            is UpdateInstallResult.Failure -> {
                installTriggered = false
                setUpdateError(result.error, apkUrl)
            }
        }
    }

    private fun UpdateState.State.Status.isBusy() =
        this is UpdateState.State.Status.Downloading || this is UpdateState.State.Status.Installing

    private fun setUpdateError(
        error: Throwable,
        apkUrl: String,
    ) {
        val message = error.message ?: stringProvider.getString(Res.string.update_error_fallback_message)
        setState {
            copy(
                status = UpdateState.State.Status.Error(
                    message = message,
                    apkUrl = apkUrl,
                    required = availableStatus?.required == true,
                ),
            )
        }
    }

    private fun currentUpdateVersion(): String? =
        updateVersion ?: (currentState.status as? UpdateState.State.Status.Available)?.version
}
