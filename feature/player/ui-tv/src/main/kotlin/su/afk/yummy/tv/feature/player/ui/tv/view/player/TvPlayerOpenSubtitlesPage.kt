package su.afk.yummy.tv.feature.player.ui.tv.view.player

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.feature.player.model.OpenSubtitlesUiState
import su.afk.yummy.tv.feature.player.presentation.R
import su.afk.yummy.tv.feature.player.ui.tv.model.TvOpenSubtitlesActions
import su.afk.yummy.tv.feature.player.ui.tv.view.player.opensubtitles.TvOpenSubtitlesLanguageSection
import su.afk.yummy.tv.feature.player.ui.tv.view.player.opensubtitles.TvOpenSubtitlesManualQuerySection
import su.afk.yummy.tv.feature.player.ui.tv.view.player.opensubtitles.TvOpenSubtitlesResultsSection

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
    TvOpenSubtitlesLanguageSection(
        language = state.language,
        languageDraft = languageDraft,
        customLanguageVisible = customLanguageVisible,
        entryFocus = entryFocus,
        textFieldColors = textFieldColors,
        onLanguageDraftChange = { languageDraft = it },
        onToggleCustomLanguage = { customLanguageVisible = !customLanguageVisible },
        onApplyLanguage = { code ->
            languageDraft = code
            actions.onLanguageChange(code)
            customLanguageVisible = false
        },
    )

    TvOpenSubtitlesManualQuerySection(
        state = state,
        manualQueryVisible = manualQueryVisible,
        textFieldColors = textFieldColors,
        onToggleManualQuery = { manualQueryVisible = !manualQueryVisible },
        actions = actions,
    )

    TvPlayerSettingsHeader(stringResource(R.string.player_opensubtitles_results_title))

    TvOpenSubtitlesResultsSection(
        state = state,
        activeExternalSubtitleId = activeExternalSubtitleId,
        actions = actions,
        onShowAllLanguages = {
            languageDraft = ""
            customLanguageVisible = false
            actions.onLanguageChange("")
        },
        onDone = onDone,
    )
}
