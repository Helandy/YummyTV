package su.afk.yummy.tv.feature.videodownload.ui.desktop.utils

import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.downloads_status_done
import su.afk.yummy.tv.core.designsystem.desktop.downloads_status_failed
import su.afk.yummy.tv.core.designsystem.desktop.downloads_status_missing
import su.afk.yummy.tv.core.designsystem.desktop.downloads_status_needs_ffmpeg
import su.afk.yummy.tv.core.designsystem.desktop.downloads_status_needs_link
import su.afk.yummy.tv.core.designsystem.desktop.downloads_status_paused
import su.afk.yummy.tv.core.designsystem.desktop.downloads_status_queued
import su.afk.yummy.tv.core.designsystem.desktop.downloads_status_running
import su.afk.yummy.tv.domain.videodownload.model.DownloadStatus

internal fun DownloadStatus.labelRes(): StringResource = when (this) {
    DownloadStatus.Queued -> Res.string.downloads_status_queued
    DownloadStatus.Running -> Res.string.downloads_status_running
    DownloadStatus.Paused -> Res.string.downloads_status_paused
    DownloadStatus.Failed -> Res.string.downloads_status_failed
    DownloadStatus.Done -> Res.string.downloads_status_done
    DownloadStatus.NeedsLink -> Res.string.downloads_status_needs_link
    DownloadStatus.NeedsFfmpeg -> Res.string.downloads_status_needs_ffmpeg
    DownloadStatus.Missing -> Res.string.downloads_status_missing
}

internal fun formatDownloadedBytes(bytes: Long): String = "%.1f MiB".format(bytes / 1048576.0)
