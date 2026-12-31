package su.afk.yummy.tv.feature.library.ui.desktop.transfer.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopFilterPill
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPrimaryPill
import su.afk.yummy.tv.core.designsystem.desktop.DesktopTonalPill
import su.afk.yummy.tv.domain.library.model.ExternalListFormat
import su.afk.yummy.tv.feature.library.resources.Res
import su.afk.yummy.tv.feature.library.resources.library_transfer_export_description
import su.afk.yummy.tv.feature.library.resources.library_transfer_export_done_title
import su.afk.yummy.tv.feature.library.resources.library_transfer_export_format_label
import su.afk.yummy.tv.feature.library.resources.library_transfer_export_save
import su.afk.yummy.tv.feature.library.resources.library_transfer_export_saved_path
import su.afk.yummy.tv.feature.library.resources.library_transfer_export_share
import su.afk.yummy.tv.feature.library.resources.library_transfer_export_skipped_favorites
import su.afk.yummy.tv.feature.library.resources.library_transfer_export_skipped_no_id
import su.afk.yummy.tv.feature.library.resources.library_transfer_exporting
import su.afk.yummy.tv.feature.library.resources.library_transfer_file_saved_toast
import su.afk.yummy.tv.feature.library.resources.library_transfer_section_export
import su.afk.yummy.tv.feature.library.transfer.ListTransferState
import su.afk.yummy.tv.feature.library.ui.desktop.transfer.utils.externalFormatLabel

@Composable
internal fun ListTransferExportSection(
    state: ListTransferState.State,
    noticePath: String?,
    onEvent: (ListTransferState.Event) -> Unit,
) {
    Text(stringResource(Res.string.library_transfer_section_export), style = MaterialTheme.typography.titleLarge)
    Text(stringResource(Res.string.library_transfer_export_description))
    Text(stringResource(Res.string.library_transfer_export_format_label))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ExternalListFormat.entries.forEach { format ->
            DesktopFilterPill(
                text = stringResource(externalFormatLabel(format)),
                selected = state.exportFormat == format,
                onClick = { onEvent(ListTransferState.Event.ExportFormatSelected(format)) },
            )
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        DesktopPrimaryPill(
            text = stringResource(Res.string.library_transfer_export_save),
            icon = DesktopIcons.Downloads,
            enabled = !state.isBusy,
            onClick = { onEvent(ListTransferState.Event.ExportSaveClicked) },
            modifier = Modifier.testTag("saveListExport"),
        )
        DesktopTonalPill(
            text = stringResource(Res.string.library_transfer_export_share),
            icon = DesktopIcons.OpenExternal,
            enabled = !state.isBusy,
            onClick = { onEvent(ListTransferState.Event.ExportShareClicked) },
            modifier = Modifier.testTag("shareListExport"),
        )
    }
    if (state.isExporting) {
        CircularProgressIndicator()
        Text(stringResource(Res.string.library_transfer_exporting))
    }
    state.exportSummary?.let { summary ->
        Text(
            stringResource(Res.string.library_transfer_export_done_title, summary.exportedCount),
            style = MaterialTheme.typography.titleMedium,
        )
        summary.savedPath?.let { Text(stringResource(Res.string.library_transfer_export_saved_path, it)) }
        if (summary.skippedWithoutExternalIdCount > 0) {
            Text(
                stringResource(
                    Res.string.library_transfer_export_skipped_no_id,
                    summary.skippedWithoutExternalIdCount,
                ),
            )
        }
        if (summary.skippedFavoriteOnlyCount > 0) {
            Text(
                stringResource(
                    Res.string.library_transfer_export_skipped_favorites,
                    summary.skippedFavoriteOnlyCount,
                ),
            )
        }
    }
    noticePath?.let { path ->
        Text(
            if (path.isBlank()) {
                stringResource(Res.string.library_transfer_file_saved_toast)
            } else {
                stringResource(Res.string.library_transfer_export_saved_path, path)
            },
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
