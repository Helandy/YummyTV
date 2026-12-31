package su.afk.yummy.tv.feature.player.ui.tv.view.player.opensubtitles

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.focus.rememberTvTextFieldEditing
import su.afk.yummy.tv.core.designsystem.focus.tvTextFieldEditing
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesMediaType
import su.afk.yummy.tv.feature.player.model.OpenSubtitlesUiState
import su.afk.yummy.tv.feature.player.presentation.R
import su.afk.yummy.tv.feature.player.ui.tv.model.TvOpenSubtitlesActions
import su.afk.yummy.tv.feature.player.ui.tv.view.player.PlayerSelectionItem
import su.afk.yummy.tv.feature.player.ui.tv.view.player.TvPlayerSettingsHeader
import su.afk.yummy.tv.feature.player.ui.tv.view.player.TvPlayerSettingsMenuRow
import su.afk.yummy.tv.feature.player.ui.tv.view.player.TvPlayerSettingsStepperRow

@Composable
internal fun TvOpenSubtitlesManualQuerySection(
    state: OpenSubtitlesUiState,
    manualQueryVisible: Boolean,
    textFieldColors: TextFieldColors,
    onToggleManualQuery: () -> Unit,
    actions: TvOpenSubtitlesActions,
) {
    val queryFieldEditing = rememberTvTextFieldEditing()
    val seasonEpisodeLabel = stringResource(
        R.string.player_opensubtitles_season_episode_summary,
        state.season,
        state.episode,
    )
    val querySummary = buildString {
        append(state.resolvedTitle ?: state.queryText.ifBlank { state.resolvedImdbId.orEmpty() })
        if (state.mediaType == OpenSubtitlesMediaType.SERIES) {
            if (isNotEmpty()) append(" • ")
            append(seasonEpisodeLabel)
        }
    }
    TvPlayerSettingsMenuRow(
        label = stringResource(R.string.player_opensubtitles_manual_query_toggle),
        value = querySummary.take(18),
        showChevron = false,
        onClick = onToggleManualQuery,
    )

    if (!manualQueryVisible) return

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(
            value = state.queryText,
            onValueChange = actions.onQueryChange,
            label = { Text(stringResource(R.string.player_opensubtitles_query_hint)) },
            readOnly = !queryFieldEditing.isEditing,
            singleLine = true,
            colors = textFieldColors,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    queryFieldEditing.stop()
                    actions.onSearchSubmit()
                },
            ),
            modifier = Modifier
                .fillMaxWidth()
                .tvTextFieldEditing(queryFieldEditing),
        )
        TvPlayerSettingsMenuRow(
            label = stringResource(R.string.player_opensubtitles_type_label),
            value = stringResource(
                if (state.mediaType == OpenSubtitlesMediaType.SERIES) {
                    R.string.player_opensubtitles_type_series
                } else {
                    R.string.player_opensubtitles_type_movie
                },
            ),
            showChevron = false,
            onClick = {
                val next = if (state.mediaType == OpenSubtitlesMediaType.SERIES) {
                    OpenSubtitlesMediaType.MOVIE
                } else {
                    OpenSubtitlesMediaType.SERIES
                }
                actions.onMediaTypeChange(next)
            },
        )
        if (state.mediaType == OpenSubtitlesMediaType.SERIES) {
            TvPlayerSettingsStepperRow(
                label = stringResource(R.string.player_opensubtitles_season_label),
                value = state.season.toString(),
                onStep = { dir -> actions.onSeasonChange(state.season + dir) },
            )
            TvPlayerSettingsStepperRow(
                label = stringResource(R.string.player_opensubtitles_episode_label),
                value = state.episode.toString(),
                onStep = { dir -> actions.onEpisodeChange(state.episode + dir) },
            )
        }
        TvPlayerSettingsMenuRow(
            label = stringResource(R.string.player_opensubtitles_search_button),
            value = "",
            showChevron = false,
            onClick = { actions.onSearchSubmit() },
        )
        if (state.candidates.size > 1) {
            TvPlayerSettingsHeader(stringResource(R.string.player_opensubtitles_candidates_title))
            state.candidates.take(4).forEach { candidate ->
                val label = buildString {
                    append(candidate.title)
                    candidate.year?.let { append(" ($it)") }
                }
                PlayerSelectionItem(
                    label = label,
                    metaContent = {},
                    selected = candidate.imdbId == state.resolvedImdbId,
                    enabled = true,
                    onExitDown = null,
                    onClick = { actions.onCandidateSelected(candidate) },
                )
            }
        }
    }
}
