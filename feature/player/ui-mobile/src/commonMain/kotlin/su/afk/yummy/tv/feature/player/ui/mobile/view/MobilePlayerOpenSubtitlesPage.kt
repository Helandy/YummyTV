package su.afk.yummy.tv.feature.player.ui.mobile.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesCandidateTitle
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesItem
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesMediaType
import su.afk.yummy.tv.feature.player.model.OpenSubtitlesUiState
import su.afk.yummy.tv.feature.player.resources.Res
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_title
import su.afk.yummy.tv.feature.player.ui.common.android.utils.OPEN_SUBTITLES_QUICK_LANGUAGES
import su.afk.yummy.tv.feature.player.ui.mobile.view.opensubtitles.MobileOpenSubtitlesLanguageSection
import su.afk.yummy.tv.feature.player.ui.mobile.view.opensubtitles.MobileOpenSubtitlesManualQuerySection
import su.afk.yummy.tv.feature.player.ui.mobile.view.opensubtitles.MobileOpenSubtitlesResultsSection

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
            MobileOpenSubtitlesLanguageSection(
                language = state.language,
                isCustomLanguage = isCustomLanguage,
                isLoading = state.isLoading,
                languageDraft = languageDraft,
                customLanguageExpanded = customLanguageExpanded,
                onLanguageDraftChange = { languageDraft = it },
                onToggleCustomLanguage = { customLanguageExpanded = !customLanguageExpanded },
                onApplyLanguage = { code ->
                    languageDraft = code
                    customLanguageExpanded = false
                    onLanguageChange(code)
                },
            )

            MobileOpenSubtitlesManualQuerySection(
                state = state,
                manualQueryExpanded = manualQueryExpanded,
                onToggleManualQuery = { manualQueryExpanded = !manualQueryExpanded },
                onQueryChange = onQueryChange,
                onSeasonChange = onSeasonChange,
                onEpisodeChange = onEpisodeChange,
                onMediaTypeChange = onMediaTypeChange,
                onCandidateSelected = onCandidateSelected,
                onSearchSubmit = onSearchSubmit,
            )
        }

        HorizontalDivider()

        MobileOpenSubtitlesResultsSection(
            state = state,
            activeExternalSubtitleId = activeExternalSubtitleId,
            onSearchSubmit = onSearchSubmit,
            onShowAllLanguages = {
                languageDraft = ""
                customLanguageExpanded = false
                onLanguageChange("")
            },
            onItemSelected = onItemSelected,
        )
    }
}
