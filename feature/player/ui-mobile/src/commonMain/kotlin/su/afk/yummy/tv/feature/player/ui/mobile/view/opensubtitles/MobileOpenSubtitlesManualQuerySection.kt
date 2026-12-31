package su.afk.yummy.tv.feature.player.ui.mobile.view.opensubtitles

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesCandidateTitle
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesMediaType
import su.afk.yummy.tv.feature.player.model.OpenSubtitlesUiState
import su.afk.yummy.tv.feature.player.resources.Res
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_episode_label
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_manual_query_hide
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_manual_query_toggle
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_other_matches
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_query_hint
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_query_label
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_search_button
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_season_episode_summary
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_season_label
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_type_movie
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_type_series
import su.afk.yummy.tv.feature.player.ui.mobile.view.MobilePlayerOpenSubtitlesStepper

@Composable
internal fun MobileOpenSubtitlesManualQuerySection(
    state: OpenSubtitlesUiState,
    manualQueryExpanded: Boolean,
    onToggleManualQuery: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSeasonChange: (Int) -> Unit,
    onEpisodeChange: (Int) -> Unit,
    onMediaTypeChange: (OpenSubtitlesMediaType) -> Unit,
    onCandidateSelected: (OpenSubtitlesCandidateTitle) -> Unit,
    onSearchSubmit: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val seasonEpisodeLabel = stringResource(
            Res.string.player_opensubtitles_season_episode_summary,
            state.season,
            state.episode,
        )
        val summary = buildString {
            append(state.resolvedTitle ?: state.queryText.ifBlank { state.resolvedImdbId.orEmpty() })
            if (state.mediaType == OpenSubtitlesMediaType.SERIES) {
                if (isNotEmpty()) append(" • ")
                append(seasonEpisodeLabel)
            }
        }
        Text(
            text = summary.ifBlank { stringResource(Res.string.player_opensubtitles_manual_query_toggle) },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        IconButton(
            onClick = onToggleManualQuery,
            modifier = Modifier.size(36.dp),
        ) {
            Icon(
                imageVector = if (manualQueryExpanded) Icons.Filled.ExpandLess else Icons.Filled.Edit,
                contentDescription = stringResource(
                    if (manualQueryExpanded) {
                        Res.string.player_opensubtitles_manual_query_hide
                    } else {
                        Res.string.player_opensubtitles_manual_query_toggle
                    },
                ),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        }
    }

    if (!manualQueryExpanded) return

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                value = state.queryText,
                onValueChange = onQueryChange,
                label = { Text(stringResource(Res.string.player_opensubtitles_query_label)) },
                placeholder = { Text(stringResource(Res.string.player_opensubtitles_query_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearchSubmit() }),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.mediaType == OpenSubtitlesMediaType.SERIES,
                    onClick = { onMediaTypeChange(OpenSubtitlesMediaType.SERIES) },
                    label = { Text(stringResource(Res.string.player_opensubtitles_type_series)) },
                )
                FilterChip(
                    selected = state.mediaType == OpenSubtitlesMediaType.MOVIE,
                    onClick = { onMediaTypeChange(OpenSubtitlesMediaType.MOVIE) },
                    label = { Text(stringResource(Res.string.player_opensubtitles_type_movie)) },
                )
            }
            if (state.mediaType == OpenSubtitlesMediaType.SERIES) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    MobilePlayerOpenSubtitlesStepper(
                        label = stringResource(Res.string.player_opensubtitles_season_label),
                        value = state.season,
                        canDecrement = state.season > 1,
                        onDecrement = { onSeasonChange(state.season - 1) },
                        onIncrement = { onSeasonChange(state.season + 1) },
                        modifier = Modifier.weight(1f),
                    )
                    MobilePlayerOpenSubtitlesStepper(
                        label = stringResource(Res.string.player_opensubtitles_episode_label),
                        value = state.episode,
                        canDecrement = state.episode > 1,
                        onDecrement = { onEpisodeChange(state.episode - 1) },
                        onIncrement = { onEpisodeChange(state.episode + 1) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            if (state.candidates.size > 1) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(Res.string.player_opensubtitles_other_matches),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        state.candidates.forEach { candidate ->
                            val label = buildString {
                                append(candidate.title)
                                candidate.year?.let { append(" ($it)") }
                            }
                            FilterChip(
                                selected = candidate.imdbId == state.resolvedImdbId,
                                onClick = { onCandidateSelected(candidate) },
                                label = {
                                    Text(
                                        text = label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                            )
                        }
                    }
                }
            }
            Button(
                onClick = onSearchSubmit,
                enabled = !state.isLoading,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(Res.string.player_opensubtitles_search_button))
            }
        }
    }
}
