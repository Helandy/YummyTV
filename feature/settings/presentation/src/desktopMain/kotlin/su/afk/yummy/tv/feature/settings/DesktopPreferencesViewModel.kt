package su.afk.yummy.tv.feature.settings

import androidx.lifecycle.ViewModel
import java.io.File
import kotlinx.coroutines.flow.first
import su.afk.yummy.tv.core.model.settings.*
import su.afk.yummy.tv.core.preferences.settings.EpisodePushSettingsStore
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.domain.settings.repository.TorrServerProbeRepository

class DesktopPreferencesViewModel(
    private val settings: SettingsStore,
    private val pushes: EpisodePushSettingsStore,
    private val server: TorrServerProbeRepository,
) : ViewModel() {
    val videoDownloadWifiOnly = settings.videoDownloadWifiOnly
    suspend fun setVideoDownloadWifiOnly(value: Boolean) = settings.setVideoDownloadWifiOnly(value)
    val showCatalogTitleYear = settings.showCatalogTitleYear
    suspend fun setShowCatalogTitleYear(value: Boolean) = settings.setShowCatalogTitleYear(value)
    val showLibraryTitleYear = settings.showLibraryTitleYear
    suspend fun setShowLibraryTitleYear(value: Boolean) = settings.setShowLibraryTitleYear(value)
    val minimalDetails = settings.minimalDetails
    suspend fun setMinimalDetails(value: Boolean) = settings.setMinimalDetails(value)
    val saveLastSearchEnabled = settings.saveLastSearchEnabled
    suspend fun setSaveLastSearchEnabled(value: Boolean) = settings.setSaveLastSearchEnabled(value)
    val seasonalDecorationsEnabled = settings.seasonalDecorationsEnabled
    suspend fun setSeasonalDecorationsEnabled(value: Boolean) = settings.setSeasonalDecorationsEnabled(value)
    val autoManageLibraryLists = settings.autoManageLibraryLists
    suspend fun setAutoManageLibraryLists(value: Boolean) = settings.setAutoManageLibraryLists(value)
    val betaUpdatesEnabled = settings.betaUpdatesEnabled
    suspend fun setBetaUpdatesEnabled(value: Boolean) = settings.setBetaUpdatesEnabled(value)
    val enabled = pushes.enabled
    suspend fun setEnabled(value: Boolean) = pushes.setEnabled(value)
    val libraryEnabled = pushes.libraryEnabled
    suspend fun setLibraryEnabled(value: Boolean) = pushes.setLibraryEnabled(value)
    val videoExportAutoEnabled = settings.videoExportAutoEnabled
    suspend fun setVideoExportAutoEnabled(value: Boolean) = settings.setVideoExportAutoEnabled(value)
    val appLogRecordingEnabled = settings.appLogRecordingEnabled
    suspend fun setAppLogRecordingEnabled(value: Boolean) = settings.setAppLogRecordingEnabled(value)

    val homeBlocks = settings.homeBlocks
    val detailsSections = settings.detailsSections
    val libraryTabOrder = settings.libraryTabOrder
    val newEpisodesSources = settings.newEpisodesSources
    val videoExportDirectoryName = settings.videoExportDirectoryName
    val torrentSettings = settings.torrentSettings

    suspend fun setHomeBlocks(blocks: List<HomeBlockConfig>) = settings.setHomeBlocks(blocks)
    suspend fun setDetailsSections(sections: List<DetailsSectionConfig>) = settings.setDetailsSections(sections)
    suspend fun setLibraryTabOrder(order: List<LibraryTabKind>) = settings.setLibraryTabOrder(order)
    suspend fun resetOnboarding() = settings.resetOnboarding()
    suspend fun setVideoExportDirectory(path: String) = settings.setVideoExportDirectory(File(path).toURI().toASCIIString(), path)

    suspend fun toggleSource(source: NewEpisodesSource) {
        val sources = newEpisodesSources.first()
        settings.setNewEpisodesSources(if (source in sources) sources - source else sources + source)
    }

    suspend fun checkServer(address: String) = server.check(address)

    suspend fun replaceServer(address: String, previous: TorrentSettings) {
        val latest = torrentSettings.first()
        if (latest != previous || latest.torrServerUrl.trimEnd('/') == address) return
        settings.setTorrentSettings(latest.copy(torrServerUrl = address, torrServerUser = "", torrServerPassword = ""))
    }
}
