package su.afk.yummy.tv.feature.settings

import su.afk.yummy.tv.core.model.settings.AppTheme
import su.afk.yummy.tv.domain.settings.model.ClientOptions

data class ClientSettingsState(
    val draft: ClientOptions,
    val result: Result? = null,
) {
    enum class Result { Saved, Invalid }
}

sealed interface ClientSettingsEvent {
    data class ThemeChanged(val theme: String) : ClientSettingsEvent
    data class PaletteChanged(val palette: AppTheme) : ClientSettingsEvent
    data class CardSizeChanged(val cardSize: Int) : ClientSettingsEvent
    data class PosterSizeChanged(val posterSize: String) : ClientSettingsEvent
    data class InterfaceLanguageChanged(val language: String) : ClientSettingsEvent
    data class LanguageChanged(val language: String) : ClientSettingsEvent
    data class DownloadFolderChanged(val path: String) : ClientSettingsEvent
    data class MirrorBaseUrlChanged(val value: String) : ClientSettingsEvent
    data class MirrorHeaderNameChanged(val value: String) : ClientSettingsEvent
    data class MirrorTokenChanged(val value: String) : ClientSettingsEvent
    data class ApplicationTokenChanged(val value: String) : ClientSettingsEvent
    data object BrowseDownloadFolderClicked : ClientSettingsEvent
    data object SaveClicked : ClientSettingsEvent
}

sealed interface ClientSettingsEffect {
    data class PickDownloadFolder(val initialPath: String) : ClientSettingsEffect
}
