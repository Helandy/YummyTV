package su.afk.yummy.tv.feature.main.desktop

import androidx.lifecycle.ViewModel
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.domain.settings.repository.ClientSettingsRepository

/** Настройки окна и действия, доступные из разных разделов Desktop. */
class DesktopWindowViewModel(
    private val settings: ClientSettingsRepository,
    private val preferences: SettingsStore,
) : ViewModel() {
    val options = settings.state
    val tours = preferences.onboardingToursSeen
    suspend fun complete(id: String) = preferences.markOnboardingTourSeen(id)
    suspend fun seasonalAnswer(key: String, disable: Boolean) {
        if (disable) preferences.setSeasonalDecorationsEnabled(false)
        preferences.setSeasonalAnnouncedKey(key)
    }
    val main = preferences.mainSettingsSnapshot
    val seasonal = preferences.seasonalDecorationsEnabled
    val recording = preferences.appLogRecordingEnabled

    fun changeTheme(theme: String) {
        settings.update { copy(theme = theme) }
    }
}
