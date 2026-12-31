package su.afk.yummy.tv.feature.player.ui.mobile.view.opensubtitles

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesItem
import su.afk.yummy.tv.feature.player.model.OpenSubtitlesUiState
import su.afk.yummy.tv.feature.player.resources.Res
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_empty
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_empty_for_language
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_retry
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_searching
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_show_all

@Composable
internal fun MobileOpenSubtitlesResultsSection(
    state: OpenSubtitlesUiState,
    activeExternalSubtitleId: String?,
    onSearchSubmit: () -> Unit,
    onShowAllLanguages: () -> Unit,
    onItemSelected: (OpenSubtitlesItem) -> Unit,
) {
    val errorMessage = state.errorMessage
    when {
        state.isLoading -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 20.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = stringResource(Res.string.player_opensubtitles_searching),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        errorMessage != null -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
                OutlinedButton(
                    onClick = onSearchSubmit,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(Res.string.player_opensubtitles_retry))
                }
            }
        }

        state.hasSearched && state.items.isEmpty() -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val emptyText = if (state.totalAvailableCount > 0) {
                    stringResource(
                        Res.string.player_opensubtitles_empty_for_language,
                        state.language.ifBlank { "*" },
                        state.totalAvailableCount,
                    )
                } else {
                    stringResource(Res.string.player_opensubtitles_empty)
                }
                Text(
                    text = emptyText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                if (state.totalAvailableCount > 0 && state.language.isNotBlank()) {
                    OutlinedButton(
                        onClick = onShowAllLanguages,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            stringResource(
                                Res.string.player_opensubtitles_show_all,
                                state.totalAvailableCount,
                            ),
                        )
                    }
                }
            }
        }

        else -> {
            Column(modifier = Modifier.fillMaxWidth()) {
                state.items.forEach { item ->
                    val isSelected = item.id == activeExternalSubtitleId
                    val isDownloading = item.id == state.downloadingItemId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = state.downloadingItemId == null) {
                                onItemSelected(item)
                            }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val meta = listOfNotNull(
                                item.releaseGroup?.takeIf { it.isNotBlank() },
                                item.fpsMilli?.let { "${it / 1000.0} fps" },
                            ).joinToString(" • ")
                            if (meta.isNotEmpty()) {
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        when {
                            isDownloading -> CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                            )

                            isSelected -> Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}
