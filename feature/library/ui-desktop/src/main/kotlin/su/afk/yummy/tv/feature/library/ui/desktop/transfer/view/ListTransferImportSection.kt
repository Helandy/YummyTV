package su.afk.yummy.tv.feature.library.ui.desktop.transfer.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPrimaryPill
import su.afk.yummy.tv.core.designsystem.desktop.desktop_retry
import su.afk.yummy.tv.domain.library.model.AnimeListImportPhase
import su.afk.yummy.tv.domain.library.model.ImportConflictPolicy
import su.afk.yummy.tv.feature.library.resources.Res
import su.afk.yummy.tv.feature.library.resources.library_transfer_cancel
import su.afk.yummy.tv.feature.library.resources.library_transfer_change_file
import su.afk.yummy.tv.feature.library.resources.library_transfer_conflict_label
import su.afk.yummy.tv.feature.library.resources.library_transfer_conflict_overwrite
import su.afk.yummy.tv.feature.library.resources.library_transfer_conflict_overwrite_hint
import su.afk.yummy.tv.feature.library.resources.library_transfer_conflict_skip
import su.afk.yummy.tv.feature.library.resources.library_transfer_conflict_skip_hint
import su.afk.yummy.tv.feature.library.resources.library_transfer_dismiss
import su.afk.yummy.tv.feature.library.resources.library_transfer_import_cancelled_title
import su.afk.yummy.tv.feature.library.resources.library_transfer_import_description
import su.afk.yummy.tv.feature.library.resources.library_transfer_import_done_title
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
import su.afk.yummy.tv.feature.library.resources.library_transfer_retry_failed
import su.afk.yummy.tv.feature.library.resources.library_transfer_section_import
import su.afk.yummy.tv.feature.library.resources.library_transfer_select_file
import su.afk.yummy.tv.feature.library.resources.library_transfer_start_import
import su.afk.yummy.tv.feature.library.resources.library_transfer_status_count
import su.afk.yummy.tv.feature.library.resources.library_transfer_unmatched_hide
import su.afk.yummy.tv.feature.library.resources.library_transfer_unmatched_item
import su.afk.yummy.tv.feature.library.resources.library_transfer_unmatched_show
import su.afk.yummy.tv.feature.library.transfer.ListTransferState
import su.afk.yummy.tv.feature.library.ui.desktop.transfer.utils.externalFormatName
import su.afk.yummy.tv.feature.library.ui.desktop.transfer.utils.resolveUiText
import su.afk.yummy.tv.feature.library.ui.desktop.transfer.utils.transferStatusLabel
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes

@Composable
internal fun ListTransferImportSection(
    state: ListTransferState.State,
    onEvent: (ListTransferState.Event) -> Unit,
) {
    Text(stringResource(Res.string.library_transfer_section_import), style = MaterialTheme.typography.titleLarge)
    Text(stringResource(Res.string.library_transfer_import_description))
    ListTransferImportPreviewBlock(state = state, onEvent = onEvent)
    ListTransferImportProgressAndSummary(state = state, onEvent = onEvent)
    state.errorContext?.let { Text(resolveUiText(it), color = MaterialTheme.colorScheme.error) }
    state.errorMessage?.let { Text(resolveUiText(it), color = MaterialTheme.colorScheme.error) }
    if (state.canRetry) {
        TextButton(
            onClick = { onEvent(ListTransferState.Event.RetryLastActionClicked) },
            enabled = !state.isBusy,
        ) { Text(stringResource(DesktopRes.string.desktop_retry)) }
    }
    if (state.errorMessage != null) {
        TextButton(onClick = { onEvent(ListTransferState.Event.DismissError) }) {
            Text(stringResource(Res.string.library_transfer_dismiss))
        }
    }
}

@Composable
private fun ListTransferImportPreviewBlock(
    state: ListTransferState.State,
    onEvent: (ListTransferState.Event) -> Unit,
) {
    val importPreview = state.importPreview
    if (importPreview == null) {
        DesktopPrimaryPill(
            text = stringResource(Res.string.library_transfer_select_file),
            icon = DesktopIcons.Folder,
            enabled = !state.isBusy,
            onClick = { onEvent(ListTransferState.Event.PickImportFileClicked) },
            modifier = Modifier.testTag("pickImportFile"),
        )
        return
    }
    Text(
        stringResource(Res.string.library_transfer_preview_title, importPreview.totalCount),
        style = MaterialTheme.typography.titleMedium,
    )
    Text(stringResource(Res.string.library_transfer_preview_format, externalFormatName(importPreview.format)))
    Text(
        stringResource(
            Res.string.library_transfer_preview_scores_episodes,
            importPreview.ratedCount,
            importPreview.withWatchedEpisodesCount,
        ),
    )
    if (importPreview.skippedNonAnimeCount > 0) {
        Text(
            stringResource(
                Res.string.library_transfer_preview_skipped_non_anime,
                importPreview.skippedNonAnimeCount,
            ),
        )
    }
    if (importPreview.skippedInvalidCount > 0) {
        Text(
            stringResource(
                Res.string.library_transfer_preview_skipped_invalid,
                importPreview.skippedInvalidCount,
            ),
        )
    }
    importPreview.statusCounts.forEach { item ->
        Text(stringResource(Res.string.library_transfer_status_count, transferStatusLabel(item.list), item.count))
    }
    TextButton(
        onClick = { onEvent(ListTransferState.Event.PickImportFileClicked) },
        enabled = !state.isBusy,
    ) { Text(stringResource(Res.string.library_transfer_change_file)) }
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
    Text(
        stringResource(
            if (state.importOptions.conflictPolicy == ImportConflictPolicy.SKIP_EXISTING) {
                Res.string.library_transfer_conflict_skip_hint
            } else {
                Res.string.library_transfer_conflict_overwrite_hint
            },
        ),
        style = MaterialTheme.typography.bodySmall,
    )
    TransferToggle(
        stringResource(Res.string.library_transfer_option_scores_label),
        state.importOptions.importScores,
    ) { onEvent(ListTransferState.Event.ImportScoresChanged(it)) }
    TransferToggle(
        stringResource(Res.string.library_transfer_option_episodes_label),
        state.importOptions.importWatchedEpisodesLocally,
    ) { onEvent(ListTransferState.Event.ImportWatchedEpisodesChanged(it)) }
    Button(
        onClick = { onEvent(ListTransferState.Event.StartImportClicked) },
        enabled = !state.isBusy,
        modifier = Modifier.testTag("startListImport"),
    ) { Text(stringResource(Res.string.library_transfer_start_import)) }
}

@Composable
private fun ListTransferImportProgressAndSummary(
    state: ListTransferState.State,
    onEvent: (ListTransferState.Event) -> Unit,
) {
    state.importProgress?.let { progress ->
        val caption = when (progress.phase) {
            AnimeListImportPhase.RESOLVING_TITLES -> stringResource(
                Res.string.library_transfer_phase_resolving,
                progress.processed,
                progress.total,
            )

            AnimeListImportPhase.LOADING_CURRENT_LIST ->
                stringResource(Res.string.library_transfer_phase_loading_current)

            AnimeListImportPhase.APPLYING_CHANGES -> stringResource(
                Res.string.library_transfer_phase_applying,
                progress.processed,
                progress.total,
            )
        }
        Text(caption)
        LinearProgressIndicator(
            progress = {
                if (progress.total > 0) (progress.processed.toFloat() / progress.total).coerceIn(0f, 1f) else 0f
            },
            modifier = Modifier.fillMaxWidth(),
        )
        TextButton(
            onClick = { onEvent(ListTransferState.Event.CancelImportClicked) },
            enabled = !state.isCancelRequested,
        ) { Text(stringResource(Res.string.library_transfer_cancel)) }
    }
    state.importSummary?.let { summary ->
        Text(
            stringResource(
                if (summary.wasCancelled) {
                    Res.string.library_transfer_import_cancelled_title
                } else {
                    Res.string.library_transfer_import_done_title
                },
            ),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            stringResource(
                Res.string.library_transfer_import_stats_main,
                summary.addedCount,
                summary.updatedCount,
                summary.skippedExistingCount,
            ),
        )
        if (summary.unmatched.isNotEmpty()) {
            Text(stringResource(Res.string.library_transfer_import_stats_unmatched, summary.unmatched.size))
            TextButton(onClick = { onEvent(ListTransferState.Event.ToggleUnmatchedDetails) }) {
                Text(
                    stringResource(
                        if (state.showUnmatchedDetails) {
                            Res.string.library_transfer_unmatched_hide
                        } else {
                            Res.string.library_transfer_unmatched_show
                        },
                        summary.unmatched.size,
                    ),
                )
            }
            if (state.showUnmatchedDetails) {
                summary.unmatched.forEach { item ->
                    Text(stringResource(Res.string.library_transfer_unmatched_item, item.externalId, item.title))
                }
            }
        }
        if (summary.lookupFailedCount > 0) {
            Text(stringResource(Res.string.library_transfer_import_stats_lookup_failed, summary.lookupFailedCount))
        }
        if (summary.retryableCount > 0 || summary.failedCount > 0) {
            Text(stringResource(Res.string.library_transfer_import_stats_failed, summary.failedCount))
            TextButton(
                onClick = { onEvent(ListTransferState.Event.RetryFailedImportClicked) },
                enabled = !state.isBusy,
            ) { Text(stringResource(Res.string.library_transfer_retry_failed, summary.retryableCount)) }
        }
    }
}
