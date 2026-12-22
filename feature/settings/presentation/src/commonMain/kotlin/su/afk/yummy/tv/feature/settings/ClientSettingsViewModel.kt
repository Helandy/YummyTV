package su.afk.yummy.tv.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import su.afk.yummy.tv.domain.settings.model.ClientOptions
import su.afk.yummy.tv.domain.settings.repository.ClientSettingsRepository

class ClientSettingsViewModel(private val settings: ClientSettingsRepository) : ViewModel() {
    private val current = MutableStateFlow(ClientSettingsState(settings.state.value))
    val state = current.asStateFlow()

    private val effects = MutableSharedFlow<ClientSettingsEffect>(extraBufferCapacity = 4)
    val effect = effects.asSharedFlow()

    private var saved = settings.state.value

    init {
        viewModelScope.launch {
            settings.state.collect(::sync)
        }
    }

    fun onEvent(event: ClientSettingsEvent) {
        when (event) {
            is ClientSettingsEvent.ThemeChanged -> edit { copy(theme = event.theme) }
            is ClientSettingsEvent.PaletteChanged -> edit { copy(palette = event.palette) }
            is ClientSettingsEvent.CardSizeChanged -> edit { copy(cardSize = event.cardSize) }
            is ClientSettingsEvent.PosterSizeChanged -> edit { copy(posterSize = event.posterSize) }
            is ClientSettingsEvent.InterfaceLanguageChanged -> edit { copy(interfaceLanguage = event.language) }
            is ClientSettingsEvent.LanguageChanged -> edit { copy(language = event.language) }
            is ClientSettingsEvent.DownloadFolderChanged -> edit { copy(downloadFolder = event.path) }
            is ClientSettingsEvent.MirrorBaseUrlChanged -> edit { copy(mirrorBaseUrl = event.value.trim()) }
            is ClientSettingsEvent.MirrorHeaderNameChanged -> edit { copy(mirrorHeaderName = event.value.trim()) }
            is ClientSettingsEvent.MirrorTokenChanged -> edit { copy(mirrorToken = event.value.trim()) }
            is ClientSettingsEvent.ApplicationTokenChanged -> edit { copy(applicationToken = event.value.trim()) }
            ClientSettingsEvent.BrowseDownloadFolderClicked ->
                effects.tryEmit(ClientSettingsEffect.PickDownloadFolder(state.value.draft.downloadFolder))

            ClientSettingsEvent.SaveClicked -> save()
        }
    }

    private fun sync(options: ClientOptions) {
        if (saved == options) return
        saved = options
        current.value = ClientSettingsState(options)
    }

    /** При смене адреса или заголовка токен прежнего зеркала больше не применим. */
    fun edit(change: ClientOptions.() -> ClientOptions) {
        val old = state.value.draft
        val next = old.change()
        val changed = old.mirrorBaseUrl != next.mirrorBaseUrl || old.mirrorHeaderName != next.mirrorHeaderName
        current.value = ClientSettingsState(if (changed) next.copy(mirrorToken = "") else next)
    }

    fun save() {
        val draft = state.value.draft
        current.value = try {
            settings.update { draft }
            saved = settings.state.value
            ClientSettingsState(saved, ClientSettingsState.Result.Saved)
        } catch (_: IllegalArgumentException) {
            ClientSettingsState(draft, ClientSettingsState.Result.Invalid)
        }
    }
}
