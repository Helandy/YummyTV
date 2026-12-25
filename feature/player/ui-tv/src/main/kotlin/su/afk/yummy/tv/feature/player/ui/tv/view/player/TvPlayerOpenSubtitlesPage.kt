package su.afk.yummy.tv.feature.player.ui.tv.view.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.focus.rememberTvTextFieldEditing
import su.afk.yummy.tv.core.designsystem.focus.tvTextFieldEditing
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesMediaType
import su.afk.yummy.tv.feature.player.ui.common.android.utils.OPEN_SUBTITLES_QUICK_LANGUAGES
import su.afk.yummy.tv.feature.player.model.OpenSubtitlesUiState
import su.afk.yummy.tv.feature.player.ui.tv.model.TvOpenSubtitlesActions
import su.afk.yummy.tv.feature.player.presentation.R

/** Подстраница бокового меню ТВ-плеера для поиска и подключения субтитров OpenSubtitles. */
@Composable
internal fun TvPlayerOpenSubtitlesPage(
    state: OpenSubtitlesUiState,
    activeExternalSubtitleId: String?,
    entryFocus: FocusRequester,
    actions: TvOpenSubtitlesActions,
    onDone: () -> Unit,
) {
    var languageDraft by remember(state.language) { mutableStateOf(state.language) }
    var customLanguageVisible by remember { mutableStateOf(false) }
    var manualQueryVisible by remember { mutableStateOf(false) }
    val languageFieldEditing = rememberTvTextFieldEditing()
    val queryFieldEditing = rememberTvTextFieldEditing()

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = Color.White.copy(alpha = 0.35f),
        focusedLabelColor = MaterialTheme.colorScheme.primary,
        unfocusedLabelColor = Color.White.copy(alpha = 0.7f),
        cursorColor = MaterialTheme.colorScheme.primary,
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(bottom = 8.dp),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.7f),
            modifier = Modifier.size(28.dp),
        )
        TvPlayerSettingsTitle(stringResource(R.string.player_opensubtitles_title))
    }

    // Быстрый выбор языка с пульта.
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        OPEN_SUBTITLES_QUICK_LANGUAGES.forEachIndexed { index, code ->
            val selected = state.language.trim().equals(code, ignoreCase = true)
            TvPlayerSettingsMenuRow(
                label = code.uppercase(),
                value = if (selected) "✓" else "",
                showChevron = false,
                onClick = {
                    languageDraft = code
                    actions.onLanguageChange(code)
                },
                modifier = Modifier
                    .weight(1f)
                    .then(if (index == 0) Modifier.focusRequester(entryFocus) else Modifier),
            )
        }
    }

    TvPlayerSettingsMenuRow(
        label = stringResource(R.string.player_opensubtitles_language_label),
        value = state.language.ifBlank { "*" }.uppercase(),
        showChevron = false,
        onClick = { customLanguageVisible = !customLanguageVisible },
    )

    if (customLanguageVisible) {
        OutlinedTextField(
            value = languageDraft,
            onValueChange = { languageDraft = it },
            label = { Text(stringResource(R.string.player_opensubtitles_language_hint)) },
            readOnly = !languageFieldEditing.isEditing,
            singleLine = true,
            colors = textFieldColors,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    languageFieldEditing.stop()
                    actions.onLanguageChange(languageDraft)
                    customLanguageVisible = false
                },
            ),
            modifier = Modifier
                .fillMaxWidth()
                .tvTextFieldEditing(languageFieldEditing),
        )
        TvPlayerSettingsMenuRow(
            label = stringResource(R.string.player_opensubtitles_search_button),
            value = "",
            showChevron = false,
            onClick = {
                actions.onLanguageChange(languageDraft)
                customLanguageVisible = false
            },
        )
    }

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
        onClick = { manualQueryVisible = !manualQueryVisible },
    )

    if (manualQueryVisible) {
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

    TvPlayerSettingsHeader(stringResource(R.string.player_opensubtitles_results_title))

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
                    onClick = {
                        languageDraft = ""
                        customLanguageVisible = false
                        actions.onLanguageChange("")
                    },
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
