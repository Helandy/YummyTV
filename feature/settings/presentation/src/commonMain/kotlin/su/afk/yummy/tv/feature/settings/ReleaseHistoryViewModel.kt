package su.afk.yummy.tv.feature.settings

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
) : ViewModel() {
    private val handler = ReleaseHistoryHandler(history)
    private val status = MutableStateFlow<ReleaseNotesStatus>(ReleaseNotesStatus.Idle)
    val state = status.asStateFlow()

    init { load() }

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
