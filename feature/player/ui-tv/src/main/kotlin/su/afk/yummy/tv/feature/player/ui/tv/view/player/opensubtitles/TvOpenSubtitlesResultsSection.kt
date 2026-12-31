package su.afk.yummy.tv.feature.player.ui.tv.view.player.opensubtitles

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.feature.player.model.OpenSubtitlesUiState
import su.afk.yummy.tv.feature.player.presentation.R
import su.afk.yummy.tv.feature.player.ui.tv.model.TvOpenSubtitlesActions
import su.afk.yummy.tv.feature.player.ui.tv.view.player.PlayerSelectionItem
import su.afk.yummy.tv.feature.player.ui.tv.view.player.TvPlayerSettingsMenuRow

@Composable
internal fun TvOpenSubtitlesResultsSection(
    state: OpenSubtitlesUiState,
    activeExternalSubtitleId: String?,
    actions: TvOpenSubtitlesActions,
    onShowAllLanguages: () -> Unit,
    onDone: () -> Unit,
) {
    val errorMessage = state.errorMessage
    when {
        state.isLoading -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.player_opensubtitles_searching),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f),
                )
            }
        }

        errorMessage != null -> {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            )
            TvPlayerSettingsMenuRow(
                label = stringResource(R.string.player_opensubtitles_retry),
                value = "",
                showChevron = false,
                onClick = { actions.onSearchSubmit() },
            )
        }

        state.hasSearched && state.items.isEmpty() -> {
            val emptyText = if (state.totalAvailableCount > 0) {
                stringResource(
                    R.string.player_opensubtitles_empty_for_language,
                    state.language.ifBlank { "*" },
                    state.totalAvailableCount,
                )
            } else {
                stringResource(R.string.player_opensubtitles_empty)
            }
            Text(
                text = emptyText,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            )
            if (state.totalAvailableCount > 0 && state.language.isNotBlank()) {
                TvPlayerSettingsMenuRow(
                    label = stringResource(
                        R.string.player_opensubtitles_show_all,
                        state.totalAvailableCount,
                    ),
                    value = "",
                    showChevron = false,
                    onClick = onShowAllLanguages,
                )
            }
        }

        else -> {
            state.items.forEach { item ->
                val isSelected = item.id == activeExternalSubtitleId
                val isDownloading = item.id == state.downloadingItemId
                PlayerSelectionItem(
                    label = item.label,
                    labelMaxLines = 2,
                    metaContent = { contentColor ->
                        if (isDownloading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = contentColor,
                            )
                        } else {
                            val meta = listOfNotNull(
                                item.releaseGroup?.takeIf { it.isNotBlank() },
                                item.fpsMilli?.let { "${it / 1000.0} fps" },
                            ).joinToString(" • ")
                            if (meta.isNotEmpty()) {
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = contentColor.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    },
                    selected = isSelected,
                    enabled = state.downloadingItemId == null,
                    onExitDown = null,
                    onClick = {
                        actions.onItemSelected(item)
                        onDone()
                    },
                )
            }
        }
    }
}
