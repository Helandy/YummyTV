package su.afk.yummy.desktop

import su.afk.yummy.desktop.downloads.DownloadManager
import su.afk.yummy.settings.domain.repository.ClientSettingsRepository

class DesktopServices(
    val settings: ClientSettingsRepository,
    val downloads: DownloadManager,
)
