package su.afk.yummy.tv.feature.player.ui.tv.view.player.opensubtitles

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.focus.rememberTvTextFieldEditing
import su.afk.yummy.tv.core.designsystem.focus.tvTextFieldEditing
import su.afk.yummy.tv.feature.player.presentation.R
import su.afk.yummy.tv.feature.player.ui.common.android.utils.OPEN_SUBTITLES_QUICK_LANGUAGES
import su.afk.yummy.tv.feature.player.ui.tv.view.player.TvPlayerSettingsMenuRow

@Composable
internal fun TvOpenSubtitlesLanguageSection(
    language: String,
    languageDraft: String,
    customLanguageVisible: Boolean,
    entryFocus: FocusRequester,
    textFieldColors: TextFieldColors,
    onLanguageDraftChange: (String) -> Unit,
    onToggleCustomLanguage: () -> Unit,
    onApplyLanguage: (String) -> Unit,
) {
    val languageFieldEditing = rememberTvTextFieldEditing()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        OPEN_SUBTITLES_QUICK_LANGUAGES.forEachIndexed { index, code ->
            val selected = language.trim().equals(code, ignoreCase = true)
            TvPlayerSettingsMenuRow(
                label = code.uppercase(),
                value = if (selected) "✓" else "",
                showChevron = false,
                onClick = { onApplyLanguage(code) },
                modifier = Modifier
                    .weight(1f)
                    .then(if (index == 0) Modifier.focusRequester(entryFocus) else Modifier),
            )
        }
    }

    TvPlayerSettingsMenuRow(
        label = stringResource(R.string.player_opensubtitles_language_label),
        value = language.ifBlank { "*" }.uppercase(),
        showChevron = false,
        onClick = onToggleCustomLanguage,
    )

    if (customLanguageVisible) {
        OutlinedTextField(
            value = languageDraft,
            onValueChange = onLanguageDraftChange,
            label = { Text(stringResource(R.string.player_opensubtitles_language_hint)) },
            readOnly = !languageFieldEditing.isEditing,
            singleLine = true,
            colors = textFieldColors,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    languageFieldEditing.stop()
                    onApplyLanguage(languageDraft)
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
            onClick = { onApplyLanguage(languageDraft) },
        )
    }
}
