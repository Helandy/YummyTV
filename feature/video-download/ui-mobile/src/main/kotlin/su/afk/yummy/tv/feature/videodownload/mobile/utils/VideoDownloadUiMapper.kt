package su.afk.yummy.tv.feature.videodownload.mobile.utils

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.common.player.playerDisplayName
import su.afk.yummy.tv.core.designsystem.utils.dubbingDisplayName
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadItem
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadStatus
import su.afk.yummy.tv.domain.videodownload.model.VideoExportStatus
import su.afk.yummy.tv.feature.videodownload.resources.Res
import su.afk.yummy.tv.feature.videodownload.resources.video_download_item_disk_size
import su.afk.yummy.tv.feature.videodownload.resources.video_download_item_error_unknown
import su.afk.yummy.tv.feature.videodownload.resources.video_download_item_paused
import su.afk.yummy.tv.feature.videodownload.resources.video_download_item_progress
import su.afk.yummy.tv.feature.videodownload.resources.video_download_item_queued
import su.afk.yummy.tv.feature.videodownload.resources.video_download_item_queued_progress
import su.afk.yummy.tv.feature.videodownload.resources.video_download_item_waiting_wifi
import su.afk.yummy.tv.feature.videodownload.resources.video_export_status_copying
import su.afk.yummy.tv.feature.videodownload.resources.video_export_status_exported
import su.afk.yummy.tv.feature.videodownload.resources.video_export_status_failed
import su.afk.yummy.tv.feature.videodownload.resources.video_export_status_preparing
import su.afk.yummy.tv.feature.videodownload.resources.video_export_status_queued
import kotlin.math.roundToInt

@Composable
internal fun VideoDownloadItem.statusText(waitingForWifi: Boolean = false): String? =
    when {
        status == VideoDownloadStatus.Downloaded && exportStatus == VideoExportStatus.Queued ->
            stringResource(Res.string.video_export_status_queued)

        status == VideoDownloadStatus.Downloaded && exportStatus == VideoExportStatus.Preparing ->
            stringResource(
                Res.string.video_export_status_preparing,
                (exportProgress.coerceIn(0f, 1f) * 100).roundToInt(),
            )

        status == VideoDownloadStatus.Downloaded && exportStatus == VideoExportStatus.Copying ->
            stringResource(
                Res.string.video_export_status_copying,
                (exportProgress.coerceIn(0f, 1f) * 100).roundToInt(),
            )

        status == VideoDownloadStatus.Downloaded && exportStatus == VideoExportStatus.Exported ->
            stringResource(Res.string.video_export_status_exported)

        status == VideoDownloadStatus.Downloaded && exportStatus == VideoExportStatus.Failed ->
            stringResource(Res.string.video_export_status_failed)

        else -> when (status) {
            VideoDownloadStatus.Queued -> {
                val percent = (progress.coerceIn(0f, 1f) * 100).roundToInt()
                when {
                    waitingForWifi ->
                        stringResource(Res.string.video_download_item_waiting_wifi, percent)

                    // Нет слота загрузки: 0% означало бы, что серия уже качается.
                    percent == 0 -> stringResource(Res.string.video_download_item_queued)

                    else -> stringResource(Res.string.video_download_item_queued_progress, percent)
                }
            }

            VideoDownloadStatus.Resolving,
            VideoDownloadStatus.Downloading -> {
                val percent = (progress.coerceIn(0f, 1f) * 100).roundToInt()
                stringResource(Res.string.video_download_item_progress, percent)
            }

            VideoDownloadStatus.Paused -> {
                val percent = (progress.coerceIn(0f, 1f) * 100).roundToInt()
                stringResource(Res.string.video_download_item_paused, percent)
            }

            VideoDownloadStatus.Failed ->
                stringResource(Res.string.video_download_item_error_unknown)

            else -> null
        }
    }

@Composable
internal fun VideoDownloadItem.errorText(): String? =
    when {
        status == VideoDownloadStatus.Downloaded && exportStatus == VideoExportStatus.Failed ->
            exportErrorMessage?.takeIf(String::isNotBlank)
                ?: stringResource(Res.string.video_export_status_failed)

        status == VideoDownloadStatus.Failed ->
            errorMessage?.takeIf(String::isNotBlank)

        else -> null
    }

@Composable
internal fun VideoDownloadItem.diskSizeText(): String? {
    if (status != VideoDownloadStatus.Downloaded) return null
    val size = bytesDownloaded.formatMegabytesOrNull() ?: return null
    return stringResource(Res.string.video_download_item_disk_size, size)
}

internal fun VideoDownloadItem.dubbingLabel(): String =
    dubbing.dubbingDisplayName().ifBlank { playerName.balancerLabel() }

internal fun String.balancerLabel(): String = playerDisplayName()

internal val VideoDownloadItem.hasProgressIndicator: Boolean
    get() = status == VideoDownloadStatus.Resolving ||
        status == VideoDownloadStatus.Queued ||
        status == VideoDownloadStatus.Downloading ||
        status == VideoDownloadStatus.Paused ||
        exportStatus.isActive

internal val VideoDownloadItem.visibleProgress: Float
    get() = if (exportStatus.isActive) exportProgress else progress

internal val VideoExportStatus.isActive: Boolean
    get() = this == VideoExportStatus.Queued ||
        this == VideoExportStatus.Preparing ||
        this == VideoExportStatus.Copying

internal val VideoDownloadStatus.canPause: Boolean
    get() = this == VideoDownloadStatus.Queued ||
        this == VideoDownloadStatus.Downloading
