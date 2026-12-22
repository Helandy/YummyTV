package su.afk.yummy.tv.feature.settings.ui.tv.view

import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import su.afk.yummy.tv.core.designsystem.dialog.TvAlertDialog
import su.afk.yummy.tv.core.designsystem.focus.TvDialogButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource as androidStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.R as CoreR
import su.afk.yummy.tv.core.utils.system.CacheStorageEntry
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_cache_storage_empty
import su.afk.yummy.tv.feature.settings.resources.settings_cache_storage_loading
import su.afk.yummy.tv.feature.settings.resources.settings_cache_storage_refresh
import su.afk.yummy.tv.feature.settings.resources.settings_cache_storage_title
import su.afk.yummy.tv.feature.settings.resources.settings_cache_storage_total
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.cacheStorageFolderLabel
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.color
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.label
import su.afk.yummy.tv.core.designsystem.focus.tvBackKeyForwarding
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.core.designsystem.preview.TvScreenPreview

@Composable
internal fun CacheStorageTvDialog(
    entries: List<CacheStorageEntry>,
    totalBytes: Long,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val closeFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { closeFocusRequester.requestFocus() } }

    TvAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.settings_cache_storage_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CacheStorageRow(
                    label = stringResource(Res.string.settings_cache_storage_total),
                    size = Formatter.formatShortFileSize(context, totalBytes),
                    emphasized = true,
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                )
                if (entries.isEmpty()) {
                    Text(
                        text = stringResource(Res.string.settings_cache_storage_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    entries.forEach { entry ->
                        CacheStorageRow(
                            label = cacheStorageFolderLabel(entry.id),
                            size = Formatter.formatShortFileSize(context, entry.sizeBytes),
                            emphasized = false,
                        )
                    }
                }
            }
        },
        buttons = {
            TvDialogButton(
                onClick = onDismiss,
                modifier = Modifier.focusRequester(closeFocusRequester),
            ) {
                Text(androidStringResource(CoreR.string.common_close))
            }
            TvDialogButton(onClick = onRefresh, enabled = !isLoading) {
                Text(
                    stringResource(
                        if (isLoading) {
                            Res.string.settings_cache_storage_loading
                        } else {
                            Res.string.settings_cache_storage_refresh
                        },
                    ),
                )
            }
        },
    )
}

@Composable
private fun CacheStorageRow(
    label: String,
    size: String,
    emphasized: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (emphasized) FontWeight.SemiBold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = size,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (emphasized) FontWeight.SemiBold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@TvScreenPreview
@Composable
private fun CacheStorageTvDialogPreview() = ScreenPreviewTheme {
    CacheStorageTvDialog(
        entries = listOf(
            CacheStorageEntry(id = "image_cache", sizeBytes = 42_500_000L),
            CacheStorageEntry(id = "http_cache", sizeBytes = 8_200_000L),
        ),
        totalBytes = 50_700_000L,
        isLoading = false,
        onRefresh = {},
        onDismiss = {},
    )
}
