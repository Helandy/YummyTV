package su.afk.yummy.tv.feature.settings.handler

import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.network.yani.YaniQuotaTracker
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.domain.account.model.YaniDevAppException
import su.afk.yummy.tv.domain.account.usecase.ApplyYaniDevAppUseCase
import su.afk.yummy.tv.domain.account.usecase.CreateYaniDevAppUseCase
import su.afk.yummy.tv.domain.account.usecase.DeleteYaniDevAppUseCase
import su.afk.yummy.tv.domain.account.usecase.GetYaniDevAppsUseCase
import su.afk.yummy.tv.domain.account.usecase.RefreshYaniQuotaUseCase
import su.afk.yummy.tv.feature.settings.SettingsState

/**
 * Управляет персональными developer-приложениями YummyAnime, ручным токеном и обновлением квоты API.
 */
internal class SettingsYaniDevAppsHandler(
    private val scope: CoroutineScope,
    private val settingsStore: SettingsStore,
    private val errorHandler: ErrorHandler,
    private val createYaniDevApp: CreateYaniDevAppUseCase?,
    private val getYaniDevApps: GetYaniDevAppsUseCase?,
    private val applyYaniDevApp: ApplyYaniDevAppUseCase?,
    private val deleteYaniDevApp: DeleteYaniDevAppUseCase?,
    private val refreshYaniQuota: RefreshYaniQuotaUseCase?,
    private val yaniQuotaTracker: YaniQuotaTracker?,
    private val currentState: () -> SettingsState.State,
    private val updateState: (SettingsState.State.() -> SettingsState.State) -> Unit,
) {
    private var quotaRefreshJob: Job? = null

    fun scheduleQuotaRefresh(delayMs: Long) {
        val useCase = refreshYaniQuota ?: return
        quotaRefreshJob?.cancel()
        quotaRefreshJob = scope.launch {
            if (delayMs > 0L) delay(delayMs)
            runSuspendCatching { useCase() }
        }
    }

    fun onTokenChanged(token: String) {
        yaniQuotaTracker?.clear()
        updateState { copy(yaniApplicationToken = token, yaniAppTokenCreationError = null) }
        scope.launch {
            settingsStore.setYaniApplicationToken(token)
            // Ручной сброс на дефолтный токен не должен тут же перетираться автоподбором.
            if (token.isBlank()) {
                settingsStore.setYaniAppTokenPromptDismissed(true)
            } else if (refreshYaniQuota != null) {
                scheduleQuotaRefresh(delayMs = 600L)
            }
        }
    }

    fun createNewApplication() {
        val useCase = createYaniDevApp ?: return
        if (currentState().isCreatingYaniAppToken) return
        updateState { copy(isCreatingYaniAppToken = true, yaniAppTokenCreationError = null) }
        scope.launch {
            runSuspendCatching { useCase() }.fold(
                onSuccess = { details ->
                    updateState {
                        copy(
                            yaniApplicationToken = details.publicToken,
                            isCreatingYaniAppToken = false,
                            yaniAppTokenCreationError = null,
                        )
                    }
                    if (currentState().yaniDevApps.hasLoaded) {
                        loadDevApps(forceRefresh = false)
                    }
                },
                onFailure = { error ->
                    updateState {
                        copy(
                            isCreatingYaniAppToken = false,
                            yaniAppTokenCreationError = errorMessageFor(error),
                        )
                    }
                },
            )
        }
    }

    fun toggleDevApps() {
        val nextExpanded = !currentState().yaniDevApps.expanded
        updateState { copy(yaniDevApps = yaniDevApps.copy(expanded = nextExpanded)) }
        if (nextExpanded &&
            (!currentState().yaniDevApps.hasLoaded || currentState().yaniDevApps.errorMessage != null)
        ) {
            loadDevApps(forceRefresh = false)
        }
    }

    fun loadDevApps(forceRefresh: Boolean) {
        val useCase = getYaniDevApps ?: return
        if (currentState().yaniDevApps.isLoading) return
        updateState {
            copy(yaniDevApps = yaniDevApps.copy(isLoading = true, errorMessage = null))
        }
        scope.launch {
            runSuspendCatching { useCase(forceRefresh = forceRefresh) }.fold(
                onSuccess = { apps ->
                    updateState {
                        copy(
                            yaniDevApps = yaniDevApps.copy(
                                isLoading = false,
                                hasLoaded = true,
                                apps = apps.toImmutableList(),
                                errorMessage = null,
                            ),
                        )
                    }
                },
                onFailure = { error ->
                    updateState {
                        copy(
                            yaniDevApps = yaniDevApps.copy(
                                isLoading = false,
                                errorMessage = errorMessageFor(error),
                            ),
                        )
                    }
                },
            )
        }
    }

    fun applySelectedApp(appId: Int) {
        val useCase = applyYaniDevApp ?: return
        if (currentState().yaniDevApps.busyAppId != null) return
        updateState {
            copy(
                yaniDevApps = yaniDevApps.copy(busyAppId = appId, errorMessage = null),
                yaniAppTokenCreationError = null,
            )
        }
        scope.launch {
            runSuspendCatching { useCase(appId) }.fold(
                onSuccess = { token ->
                    updateState {
                        copy(
                            yaniApplicationToken = token,
                            yaniDevApps = yaniDevApps.copy(busyAppId = null, errorMessage = null),
                        )
                    }
                },
                onFailure = { error ->
                    updateState {
                        copy(
                            yaniDevApps = yaniDevApps.copy(
                                busyAppId = null,
                                errorMessage = errorMessageFor(error),
                            ),
                        )
                    }
                },
            )
        }
    }

    fun deleteSelectedApp(appId: Int) {
        val useCase = deleteYaniDevApp ?: return
        if (currentState().yaniDevApps.busyAppId != null) return
        updateState {
            copy(yaniDevApps = yaniDevApps.copy(busyAppId = appId, errorMessage = null))
        }
        scope.launch {
            runSuspendCatching { useCase(appId) }.fold(
                onSuccess = {
                    updateState {
                        copy(
                            yaniDevApps = yaniDevApps.copy(
                                busyAppId = null,
                                apps = yaniDevApps.apps.filterNot { it.appId == appId }.toImmutableList(),
                                errorMessage = null,
                            ),
                        )
                    }
                },
                onFailure = { error ->
                    updateState {
                        copy(
                            yaniDevApps = yaniDevApps.copy(
                                busyAppId = null,
                                errorMessage = errorMessageFor(error),
                            ),
                        )
                    }
                },
            )
        }
    }

    private fun errorMessageFor(error: Throwable): String =
        (error as? YaniDevAppException)?.message?.takeIf { it.isNotBlank() }
            ?: errorHandler.parse(error).message.takeIf { it.isNotBlank() }
            ?: ""
}
