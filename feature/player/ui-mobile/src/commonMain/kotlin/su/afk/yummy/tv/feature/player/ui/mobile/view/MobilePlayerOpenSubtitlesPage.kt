package su.afk.yummy.tv.feature.player.ui.mobile.view

import su.afk.yummy.tv.feature.player.resources.Res
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_empty
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_empty_for_language
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_episode_label
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_language_hint
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_language_label
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_manual_query_hide
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_manual_query_toggle
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_other_language
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_other_matches
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_query_hint
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_query_label
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_retry
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_search_button
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_searching
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_season_episode_summary
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_season_label
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_show_all
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_title
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_type_movie
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_type_series

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesCandidateTitle
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesItem
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesMediaType
import su.afk.yummy.tv.feature.player.ui.common.android.utils.OPEN_SUBTITLES_QUICK_LANGUAGES
import su.afk.yummy.tv.feature.player.model.OpenSubtitlesUiState

/** Страница поиска и выбора субтитров OpenSubtitles в шторке настроек мобильного плеера. */
@Composable
internal fun MobilePlayerOpenSubtitlesPage(
    state: OpenSubtitlesUiState,
    activeExternalSubtitleId: String?,
    onLanguageChange: (String) -> Unit,
    onQueryChange: (String) -> Unit,
    onSeasonChange: (Int) -> Unit,
    onEpisodeChange: (Int) -> Unit,
    onMediaTypeChange: (OpenSubtitlesMediaType) -> Unit,
    onCandidateSelected: (OpenSubtitlesCandidateTitle) -> Unit,
    onSearchSubmit: () -> Unit,
    onItemSelected: (OpenSubtitlesItem) -> Unit,
    onBack: () -> Unit,
) {
    val isCustomLanguage = state.language.trim().let { lang ->
        lang.isNotEmpty() && OPEN_SUBTITLES_QUICK_LANGUAGES.none { it.equals(lang, ignoreCase = true) }
    }
    var languageDraft by remember(state.language) { mutableStateOf(state.language) }
    var customLanguageExpanded by remember { mutableStateOf(isCustomLanguage) }
    var manualQueryExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MobilePlayerMenuPageHeader(
            title = stringResource(Res.string.player_opensubtitles_title),
            onBack = onBack,
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OPEN_SUBTITLES_QUICK_LANGUAGES.forEach { code ->
                    val selected = state.language.trim().equals(code, ignoreCase = true)
                    FilterChip(
                        selected = selected,
                        onClick = {
                            languageDraft = code
                            customLanguageExpanded = false
                            onLanguageChange(code)
                        },
                        label = { Text(code.uppercase()) },
                    )
                }
                FilterChip(
                    selected = customLanguageExpanded || isCustomLanguage,
                    onClick = { customLanguageExpanded = !customLanguageExpanded },
                    label = {
                        Text(
                            if (isCustomLanguage) {
                                state.language.trim().uppercase()
                            } else {
                                stringResource(Res.string.player_opensubtitles_other_language)
                            },
                        )
                    },
                )
            }

            if (customLanguageExpanded) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = languageDraft,
                        onValueChange = { languageDraft = it },
                        label = { Text(stringResource(Res.string.player_opensubtitles_language_label)) },
                        placeholder = { Text(stringResource(Res.string.player_opensubtitles_language_hint)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                onLanguageChange(languageDraft)
                                customLanguageExpanded = false
                            },
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = {
                            onLanguageChange(languageDraft)
                            customLanguageExpanded = false
                        },
                        enabled = !state.isLoading,
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }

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
                    onClick = { manualQueryExpanded = !manualQueryExpanded },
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

            if (manualQueryExpanded) {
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
        }

        HorizontalDivider()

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
                            onClick = {
                                languageDraft = ""
                                customLanguageExpanded = false
                                onLanguageChange("")
                            },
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
}
