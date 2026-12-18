package su.afk.yummy.tv.feature.main.desktop

import androidx.lifecycle.ViewModel
import su.afk.yummy.tv.domain.settings.repository.ClientSettingsRepository
import su.afk.yummy.tv.domain.videodownload.repository.DesktopDownloadRepository

/** Настройки окна и действия, доступные из разных разделов Desktop. */
class DesktopWindowViewModel(
    private val settings: ClientSettingsRepository,
    private val downloads: DesktopDownloadRepository,
) : ViewModel() {
    val options = settings.state

    fun changeTheme(theme: String) {
        settings.update { copy(theme = theme) }
    }

    fun enqueueEpisode(animeId: Int, title: String, episode: String, dubbing: String, url: String) {
        downloads.enqueue("$title - $episode", url, animeId, episode, dubbing)
    }
}
