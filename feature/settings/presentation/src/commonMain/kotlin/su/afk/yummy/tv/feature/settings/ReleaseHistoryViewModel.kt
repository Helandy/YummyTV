package su.afk.yummy.tv.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.domain.update.repository.DesktopReleaseRepository
import su.afk.yummy.tv.domain.update.usecase.GetAppReleaseHistoryUseCase
import su.afk.yummy.tv.domain.update.utils.isVersionNewer
import su.afk.yummy.tv.feature.settings.handler.ReleaseHistoryHandler
import su.afk.yummy.tv.feature.settings.model.ReleaseCheck
import su.afk.yummy.tv.feature.settings.model.ReleaseNotesStatus
import su.afk.yummy.tv.feature.update.navigator.UpdateDestination

class ReleaseHistoryViewModel internal constructor(
    destination: UpdateDestination,
    private val nav: INavigationManager,
    private val version: String,
    private val settings: SettingsStore,
    history: GetAppReleaseHistoryUseCase,
    private val releases: DesktopReleaseRepository,
) : ViewModel() {
    private val handler = ReleaseHistoryHandler(history)
    private val currentState = MutableStateFlow(ReleaseHistoryState(destination))
    val state = currentState.asStateFlow()
    private val effects = MutableSharedFlow<ReleaseHistoryEffect>(extraBufferCapacity = 1)
    val effect = effects.asSharedFlow()

    init {
        load()
    }

    fun onEvent(event: ReleaseHistoryEvent) {
        when (event) {
            ReleaseHistoryEvent.Back -> nav.back()
            ReleaseHistoryEvent.Load -> load()
            ReleaseHistoryEvent.Check -> checkVersion()
            ReleaseHistoryEvent.OpenLatest -> {
                val release = state.value.check as? ReleaseCheck.Available ?: return
                effects.tryEmit(ReleaseHistoryEffect.OpenUri(release.url))
            }
            ReleaseHistoryEvent.OpenReleases ->
                effects.tryEmit(ReleaseHistoryEffect.OpenUri("https://github.com/Helandy/YummyTV/releases"))
        }
    }

    private fun checkVersion() {
        if (state.value.check == ReleaseCheck.Loading) return
        currentState.update { it.copy(check = ReleaseCheck.Loading) }
        viewModelScope.launch {
            val result = runSuspendCatching {
                val latest = releases.latest(settings.betaUpdatesEnabled.first())
                if (isVersionNewer(version, latest.version)) {
                    ReleaseCheck.Available(latest.version, latest.url, latest.hasInstaller)
                } else {
                    ReleaseCheck.Current
                }
            }.getOrDefault(ReleaseCheck.Failed)
            currentState.update { it.copy(check = result) }
        }
    }

    private fun load() {
        val current = state.value.status
        val loaded = current as? ReleaseNotesStatus.Loaded
        if (current == ReleaseNotesStatus.Loading || loaded?.loadingMore == true) return
        val page = if (loaded == null) 1 else loaded.nextPage ?: return
        currentState.update {
            it.copy(status = loaded?.copy(loadingMore = true, loadMoreFailed = false) ?: ReleaseNotesStatus.Loading)
        }
        viewModelScope.launch {
            val result = handler.load(version, loaded, page) { settings.betaUpdatesEnabled.first() }
            currentState.update { it.copy(status = result) }
        }
    }
}
