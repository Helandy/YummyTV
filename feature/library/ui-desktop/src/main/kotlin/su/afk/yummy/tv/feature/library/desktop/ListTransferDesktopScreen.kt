package su.afk.yummy.tv.feature.library.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopFileDialog
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_retry
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.domain.library.model.AnimeListImportPhase
import su.afk.yummy.tv.domain.library.model.ExternalListFormat
import su.afk.yummy.tv.domain.library.model.ImportConflictPolicy
import su.afk.yummy.tv.domain.account.model.UserAnimeList
import su.afk.yummy.tv.feature.library.resources.Res
import su.afk.yummy.tv.feature.library.resources.library_transfer_account_guest
import su.afk.yummy.tv.feature.library.resources.library_transfer_account_signed_in
import su.afk.yummy.tv.feature.library.resources.library_transfer_cancel
import su.afk.yummy.tv.feature.library.resources.library_transfer_change_file
import su.afk.yummy.tv.feature.library.resources.library_transfer_conflict_label
import su.afk.yummy.tv.feature.library.resources.library_transfer_conflict_overwrite
import su.afk.yummy.tv.feature.library.resources.library_transfer_conflict_overwrite_hint
import su.afk.yummy.tv.feature.library.resources.library_transfer_conflict_skip
import su.afk.yummy.tv.feature.library.resources.library_transfer_conflict_skip_hint
import su.afk.yummy.tv.feature.library.resources.library_transfer_dismiss
import su.afk.yummy.tv.feature.library.resources.library_transfer_error_import_failed
import su.afk.yummy.tv.feature.library.resources.library_transfer_exit_import_confirm
import su.afk.yummy.tv.feature.library.resources.library_transfer_exit_import_continue
import su.afk.yummy.tv.feature.library.resources.library_transfer_exit_import_message
import su.afk.yummy.tv.feature.library.resources.library_transfer_error_export_failed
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
import su.afk.yummy.tv.feature.library.resources.library_transfer_format_mal_xml
import su.afk.yummy.tv.feature.library.resources.library_transfer_format_shikimori_json
import su.afk.yummy.tv.feature.library.resources.library_transfer_import_description
import su.afk.yummy.tv.feature.library.resources.library_transfer_import_done_title
import su.afk.yummy.tv.feature.library.resources.library_transfer_import_cancelled_title
import su.afk.yummy.tv.feature.library.resources.library_transfer_import_stats_failed
import su.afk.yummy.tv.feature.library.resources.library_transfer_import_stats_lookup_failed
import su.afk.yummy.tv.feature.library.resources.library_transfer_import_stats_main
import su.afk.yummy.tv.feature.library.resources.library_transfer_import_stats_unmatched
import su.afk.yummy.tv.feature.library.resources.library_transfer_option_episodes_label
import su.afk.yummy.tv.feature.library.resources.library_transfer_option_scores_label
import su.afk.yummy.tv.feature.library.resources.library_transfer_phase_applying
import su.afk.yummy.tv.feature.library.resources.library_transfer_phase_loading_current
import su.afk.yummy.tv.feature.library.resources.library_transfer_phase_resolving
import su.afk.yummy.tv.feature.library.resources.library_transfer_preview_format
import su.afk.yummy.tv.feature.library.resources.library_transfer_preview_scores_episodes
import su.afk.yummy.tv.feature.library.resources.library_transfer_preview_skipped_invalid
import su.afk.yummy.tv.feature.library.resources.library_transfer_preview_skipped_non_anime
import su.afk.yummy.tv.feature.library.resources.library_transfer_preview_title
import su.afk.yummy.tv.feature.library.resources.library_transfer_select_file
import su.afk.yummy.tv.feature.library.resources.library_transfer_section_export
import su.afk.yummy.tv.feature.library.resources.library_transfer_section_import
import su.afk.yummy.tv.feature.library.resources.library_transfer_start_import
import su.afk.yummy.tv.feature.library.resources.library_transfer_retry_failed
import su.afk.yummy.tv.feature.library.resources.library_transfer_subtitle
import su.afk.yummy.tv.feature.library.resources.library_transfer_status_count
import su.afk.yummy.tv.feature.library.resources.library_tab_watching
import su.afk.yummy.tv.feature.library.resources.library_tab_planned
import su.afk.yummy.tv.feature.library.resources.library_tab_completed
import su.afk.yummy.tv.feature.library.resources.library_tab_postponed
import su.afk.yummy.tv.feature.library.resources.library_tab_dropped
import su.afk.yummy.tv.feature.library.resources.library_transfer_title
import su.afk.yummy.tv.feature.library.resources.library_transfer_unmatched_hide
import su.afk.yummy.tv.feature.library.resources.library_transfer_unmatched_item
import su.afk.yummy.tv.feature.library.resources.library_transfer_unmatched_show
import su.afk.yummy.tv.feature.library.transfer.ListTransferState

@Composable
fun ListTransferDesktopScreen(
    state: ListTransferState.State,
    effect: Flow<ListTransferState.Effect>,
    onEvent: (ListTransferState.Event) -> Unit,
) {
    var noticePath by remember { mutableStateOf<String?>(null) }
    val importPickerTitle = stringResource(Res.string.library_transfer_select_file)
    val exportPickerTitle = stringResource(Res.string.library_transfer_export_save)
    LaunchedEffect(effect) {
        effect.collect { action ->
            when (action) {
                ListTransferState.Effect.OpenImportFilePicker -> {
                    DesktopFileDialog.pickFileUri(importPickerTitle)?.let { onEvent(ListTransferState.Event.ImportFileSelected(it)) }
                }
                is ListTransferState.Effect.OpenExportFileSaver -> {
                    val uri = DesktopFileDialog.pickSaveFileUri(exportPickerTitle, action.fileName)
                    if (uri == null) onEvent(ListTransferState.Event.ExportDestinationCancelled)
                    else onEvent(ListTransferState.Event.ExportDestinationSelected(uri))
                }
                is ListTransferState.Effect.ShareExportFile -> runCatching {
                    DesktopFileDialog.openFileUri(action.uriString)
                }.onFailure { onEvent(ListTransferState.Event.ExportSaverUnavailable) }
                is ListTransferState.Effect.ShowExportSavedToast -> noticePath = action.savedPath
            }
        }
    }
    if (state.showExitImportDialog) {
        AlertDialog(
            onDismissRequest = { onEvent(ListTransferState.Event.DismissExitImportDialog) },
            title = { Text(stringResource(Res.string.library_transfer_import_cancelled_title)) },
            text = { Text(stringResource(Res.string.library_transfer_exit_import_message)) },
            confirmButton = { TextButton(onClick = { onEvent(ListTransferState.Event.ConfirmExitImportClicked) }) { Text(stringResource(Res.string.library_transfer_exit_import_confirm)) } },
            dismissButton = { TextButton(onClick = { onEvent(ListTransferState.Event.DismissExitImportDialog) }) { Text(stringResource(Res.string.library_transfer_exit_import_continue)) } },
        )
    }
    BaseDesktopScreen(
        topBar = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onClick = { onEvent(ListTransferState.Event.BackClicked) }, modifier = Modifier.testTag("listTransferBack")) {
                    Text(stringResource(DesktopRes.string.desktop_back))
                }
                Text(stringResource(Res.string.library_transfer_title), style = MaterialTheme.typography.headlineSmall)
            }
        },
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(stringResource(Res.string.library_transfer_subtitle), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stringResource(if (state.isSignedIn) Res.string.library_transfer_account_signed_in else Res.string.library_transfer_account_guest))
            Text(stringResource(Res.string.library_transfer_section_import), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(Res.string.library_transfer_import_description))
            val importPreview = state.importPreview
            if (importPreview == null) {
                Button(onClick = { onEvent(ListTransferState.Event.PickImportFileClicked) }, enabled = !state.isBusy, modifier = Modifier.testTag("pickImportFile")) {
                    Text(stringResource(Res.string.library_transfer_select_file))
                }
            } else {
                Text(stringResource(Res.string.library_transfer_preview_title, importPreview.totalCount), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(Res.string.library_transfer_preview_format, externalFormatName(importPreview.format)))
                Text(stringResource(Res.string.library_transfer_preview_scores_episodes, importPreview.ratedCount, importPreview.withWatchedEpisodesCount))
                if (importPreview.skippedNonAnimeCount > 0) Text(stringResource(Res.string.library_transfer_preview_skipped_non_anime, importPreview.skippedNonAnimeCount))
                if (importPreview.skippedInvalidCount > 0) Text(stringResource(Res.string.library_transfer_preview_skipped_invalid, importPreview.skippedInvalidCount))
                importPreview.statusCounts.forEach { item ->
                    Text(stringResource(Res.string.library_transfer_status_count, transferStatusLabel(item.list), item.count))
                }
                TextButton(onClick = { onEvent(ListTransferState.Event.PickImportFileClicked) }, enabled = !state.isBusy) { Text(stringResource(Res.string.library_transfer_change_file)) }
                Text(stringResource(Res.string.library_transfer_conflict_label), style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.importOptions.conflictPolicy == ImportConflictPolicy.SKIP_EXISTING,
                        onClick = { onEvent(ListTransferState.Event.ConflictPolicySelected(ImportConflictPolicy.SKIP_EXISTING)) },
                        label = { Text(stringResource(Res.string.library_transfer_conflict_skip)) },
                    )
                    FilterChip(
                        selected = state.importOptions.conflictPolicy == ImportConflictPolicy.OVERWRITE,
                        onClick = { onEvent(ListTransferState.Event.ConflictPolicySelected(ImportConflictPolicy.OVERWRITE)) },
                        label = { Text(stringResource(Res.string.library_transfer_conflict_overwrite)) },
                    )
                }
                Text(stringResource(if (state.importOptions.conflictPolicy == ImportConflictPolicy.SKIP_EXISTING) Res.string.library_transfer_conflict_skip_hint else Res.string.library_transfer_conflict_overwrite_hint), style = MaterialTheme.typography.bodySmall)
                TransferToggle(stringResource(Res.string.library_transfer_option_scores_label), state.importOptions.importScores) {
                    onEvent(ListTransferState.Event.ImportScoresChanged(it))
                }
                TransferToggle(stringResource(Res.string.library_transfer_option_episodes_label), state.importOptions.importWatchedEpisodesLocally) {
                    onEvent(ListTransferState.Event.ImportWatchedEpisodesChanged(it))
                }
                Button(onClick = { onEvent(ListTransferState.Event.StartImportClicked) }, enabled = !state.isBusy, modifier = Modifier.testTag("startListImport")) {
                    Text(stringResource(Res.string.library_transfer_start_import))
                }
            }
            val progress = state.importProgress
            if (progress != null) {
                val caption = when (progress.phase) {
                    AnimeListImportPhase.RESOLVING_TITLES -> stringResource(Res.string.library_transfer_phase_resolving, progress.processed, progress.total)
                    AnimeListImportPhase.LOADING_CURRENT_LIST -> stringResource(Res.string.library_transfer_phase_loading_current)
                    AnimeListImportPhase.APPLYING_CHANGES -> stringResource(Res.string.library_transfer_phase_applying, progress.processed, progress.total)
                }
                Text(caption)
                LinearProgressIndicator(
                    progress = if (progress.total > 0) (progress.processed.toFloat() / progress.total).coerceIn(0f, 1f) else 0f,
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(onClick = { onEvent(ListTransferState.Event.CancelImportClicked) }, enabled = !state.isCancelRequested) { Text(stringResource(Res.string.library_transfer_cancel)) }
            }
            state.importSummary?.let { summary ->
                Text(stringResource(if (summary.wasCancelled) Res.string.library_transfer_import_cancelled_title else Res.string.library_transfer_import_done_title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(Res.string.library_transfer_import_stats_main, summary.addedCount, summary.updatedCount, summary.skippedExistingCount))
                if (summary.unmatched.isNotEmpty()) {
                    Text(stringResource(Res.string.library_transfer_import_stats_unmatched, summary.unmatched.size))
                    TextButton(onClick = { onEvent(ListTransferState.Event.ToggleUnmatchedDetails) }) {
                        Text(stringResource(if (state.showUnmatchedDetails) Res.string.library_transfer_unmatched_hide else Res.string.library_transfer_unmatched_show, summary.unmatched.size))
                    }
                    if (state.showUnmatchedDetails) summary.unmatched.forEach { item ->
                        Text(stringResource(Res.string.library_transfer_unmatched_item, item.externalId, item.title))
                    }
                }
                if (summary.lookupFailedCount > 0) Text(stringResource(Res.string.library_transfer_import_stats_lookup_failed, summary.lookupFailedCount))
                if (summary.retryableCount > 0 || summary.failedCount > 0) {
                    Text(stringResource(Res.string.library_transfer_import_stats_failed, summary.failedCount))
                    TextButton(onClick = { onEvent(ListTransferState.Event.RetryFailedImportClicked) }, enabled = !state.isBusy) { Text(stringResource(Res.string.library_transfer_retry_failed, summary.retryableCount)) }
                }
            }
            state.errorContext?.let { Text(resolveUiText(it), color = MaterialTheme.colorScheme.error) }
            state.errorMessage?.let { Text(resolveUiText(it), color = MaterialTheme.colorScheme.error) }
            if (state.canRetry) TextButton(onClick = { onEvent(ListTransferState.Event.RetryLastActionClicked) }, enabled = !state.isBusy) { Text(stringResource(DesktopRes.string.desktop_retry)) }
            if (state.errorMessage != null) TextButton(onClick = { onEvent(ListTransferState.Event.DismissError) }) { Text(stringResource(Res.string.library_transfer_dismiss)) }
            Text(stringResource(Res.string.library_transfer_section_export), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(Res.string.library_transfer_export_description))
            Text(stringResource(Res.string.library_transfer_export_format_label))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExternalListFormat.entries.forEach { format ->
                    FilterChip(
                        selected = state.exportFormat == format,
                        onClick = { onEvent(ListTransferState.Event.ExportFormatSelected(format)) },
                        label = { Text(stringResource(externalFormatLabel(format))) },
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onEvent(ListTransferState.Event.ExportSaveClicked) }, enabled = !state.isBusy, modifier = Modifier.testTag("saveListExport")) {
                    Text(stringResource(Res.string.library_transfer_export_save))
                }
                OutlinedButton(onClick = { onEvent(ListTransferState.Event.ExportShareClicked) }, enabled = !state.isBusy, modifier = Modifier.testTag("shareListExport")) {
                    Text(stringResource(Res.string.library_transfer_export_share))
                }
            }
            if (state.isExporting) { CircularProgressIndicator(); Text(stringResource(Res.string.library_transfer_exporting)) }
            state.exportSummary?.let { summary ->
                Text(stringResource(Res.string.library_transfer_export_done_title, summary.exportedCount), style = MaterialTheme.typography.titleMedium)
                summary.savedPath?.let { Text(stringResource(Res.string.library_transfer_export_saved_path, it)) }
                if (summary.skippedWithoutExternalIdCount > 0) Text(stringResource(Res.string.library_transfer_export_skipped_no_id, summary.skippedWithoutExternalIdCount))
                if (summary.skippedFavoriteOnlyCount > 0) Text(stringResource(Res.string.library_transfer_export_skipped_favorites, summary.skippedFavoriteOnlyCount))
            }
            noticePath?.let { path ->
                Text(if (path.isBlank()) stringResource(Res.string.library_transfer_file_saved_toast) else stringResource(Res.string.library_transfer_export_saved_path, path), color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun transferStatusLabel(status: UserAnimeList): String = stringResource(
    when (status) {
        UserAnimeList.WATCHING -> Res.string.library_tab_watching
        UserAnimeList.PLANNED -> Res.string.library_tab_planned
        UserAnimeList.COMPLETED -> Res.string.library_tab_completed
        UserAnimeList.POSTPONED -> Res.string.library_tab_postponed
        UserAnimeList.DROPPED -> Res.string.library_tab_dropped
    },
)

@Composable
private fun TransferToggle(label: String, checked: Boolean, onChanged: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label)
        Switch(checked = checked, onCheckedChange = onChanged)
    }
}

@Composable
private fun resolveUiText(text: UiText): String = when (text) {
    is UiText.Plain -> text.value
    is UiText.ComposeRes -> stringResource(text.resource, *text.args.toTypedArray())
    is UiText.Failure -> text.fallback?.let { resolveUiText(it) } ?: stringResource(Res.string.library_transfer_error_import_failed)
    is UiText.Res -> stringResource(Res.string.library_transfer_error_import_failed)
}

private fun externalFormatName(format: ExternalListFormat): String = when (format) {
    ExternalListFormat.MAL_XML -> "XML"
    ExternalListFormat.SHIKIMORI_JSON -> "JSON"
}

private fun externalFormatLabel(format: ExternalListFormat): StringResource = when (format) {
    ExternalListFormat.MAL_XML -> Res.string.library_transfer_format_mal_xml
    ExternalListFormat.SHIKIMORI_JSON -> Res.string.library_transfer_format_shikimori_json
}
