package su.afk.yummy.tv.feature.player.ui.mobile.view.opensubtitles

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.feature.player.resources.Res
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_language_hint
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_language_label
import su.afk.yummy.tv.feature.player.resources.player_opensubtitles_other_language
import su.afk.yummy.tv.feature.player.ui.common.android.utils.OPEN_SUBTITLES_QUICK_LANGUAGES

@Composable
internal fun MobileOpenSubtitlesLanguageSection(
    language: String,
    isCustomLanguage: Boolean,
    isLoading: Boolean,
    languageDraft: String,
    customLanguageExpanded: Boolean,
    onLanguageDraftChange: (String) -> Unit,
    onToggleCustomLanguage: () -> Unit,
    onApplyLanguage: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OPEN_SUBTITLES_QUICK_LANGUAGES.forEach { code ->
            val selected = language.trim().equals(code, ignoreCase = true)
            FilterChip(
                selected = selected,
                onClick = { onApplyLanguage(code) },
                label = { Text(code.uppercase()) },
            )
        }
        FilterChip(
            selected = customLanguageExpanded || isCustomLanguage,
            onClick = onToggleCustomLanguage,
            label = {
                Text(
                    if (isCustomLanguage) {
                        language.trim().uppercase()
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
                onValueChange = onLanguageDraftChange,
                label = { Text(stringResource(Res.string.player_opensubtitles_language_label)) },
                placeholder = { Text(stringResource(Res.string.player_opensubtitles_language_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onApplyLanguage(languageDraft) }),
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = { onApplyLanguage(languageDraft) },
                enabled = !isLoading,
            ) {
                Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}
