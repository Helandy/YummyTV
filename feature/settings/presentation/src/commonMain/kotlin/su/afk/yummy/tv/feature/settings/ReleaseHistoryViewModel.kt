package su.afk.yummy.tv.feature.settings

import su.afk.yummy.tv.domain.update.repository.DesktopReleaseRepository
import su.afk.yummy.tv.domain.update.utils.isVersionNewer
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.feature.settings.model.ReleaseCheck

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.domain.update.usecase.GetAppReleaseHistoryUseCase
import su.afk.yummy.tv.feature.settings.handler.ReleaseHistoryHandler
import su.afk.yummy.tv.feature.settings.model.ReleaseNotesStatus

class ReleaseHistoryViewModel internal constructor(
    private val version: String,
    private val settings: SettingsStore,
    history: GetAppReleaseHistoryUseCase,
    private val releases: DesktopReleaseRepository,
) : ViewModel() {
    private val handler = ReleaseHistoryHandler(history)
    private val status = MutableStateFlow<ReleaseNotesStatus>(ReleaseNotesStatus.Idle)
    val state = status.asStateFlow()

    private val check = MutableStateFlow<ReleaseCheck>(ReleaseCheck.Idle)
    val update = check.asStateFlow()

    init { load() }

    fun checkVersion() {
        if (check.value == ReleaseCheck.Loading) return
        check.value = ReleaseCheck.Loading
        viewModelScope.launch {
            check.value = runSuspendCatching {
                val latest = releases.latest(settings.betaUpdatesEnabled.first())
                if (isVersionNewer(version, latest.version)) ReleaseCheck.Available(latest.version, latest.url, latest.hasInstaller)
                else ReleaseCheck.Current
            }.getOrDefault(ReleaseCheck.Failed)
        }
    }

    fun load() {
        val current = status.value
        val loaded = current as? ReleaseNotesStatus.Loaded
        if (current == ReleaseNotesStatus.Loading || loaded?.loadingMore == true) return
        val page = if (loaded == null) 1 else loaded.nextPage ?: return
        status.value = loaded?.copy(loadingMore = true, loadMoreFailed = false) ?: ReleaseNotesStatus.Loading
        viewModelScope.launch {
            status.value = handler.load(version, loaded, page) { settings.betaUpdatesEnabled.first() }
        }
    }
}
