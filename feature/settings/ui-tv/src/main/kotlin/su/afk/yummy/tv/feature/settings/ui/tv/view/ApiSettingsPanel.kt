package su.afk.yummy.tv.feature.settings.ui.tv.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.focus.rememberTvTextFieldEditing
import su.afk.yummy.tv.core.designsystem.focus.tvTextFieldEditing
import su.afk.yummy.tv.core.designsystem.focus.tvWholeItemBringIntoView
import su.afk.yummy.tv.core.designsystem.utils.addUrlHighlights
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_yani_application_token_hint
import su.afk.yummy.tv.feature.settings.resources.settings_yani_application_token_label
import su.afk.yummy.tv.feature.settings.resources.settings_yani_application_token_placeholder
import su.afk.yummy.tv.feature.settings.resources.settings_yani_application_token_reset
import su.afk.yummy.tv.feature.settings.resources.settings_yani_application_token_reset_hint
import su.afk.yummy.tv.feature.settings.ui.tv.utils.restoreCategoryFocusOnLeft
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.color

@Composable
internal fun ApiSettingsPanel(
    token: String,
    upFocusRequester: FocusRequester,
    contentFocusRequester: FocusRequester? = null,
    restoreUpToTab: Boolean = true,
    canReset: Boolean,
    onTokenChanged: (String) -> Unit,
    onReset: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(Res.string.settings_yani_application_token_label),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        val editing = rememberTvTextFieldEditing()
        OutlinedTextField(
            value = token,
            onValueChange = onTokenChanged,
            readOnly = !editing.isEditing,
            placeholder = { Text(stringResource(Res.string.settings_yani_application_token_placeholder)) },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { editing.stop() }),
            modifier = Modifier
                .fillMaxWidth()
                .tvWholeItemBringIntoView()
                .tvTextFieldEditing(editing)
                .then(
                    if (contentFocusRequester != null) {
                        Modifier.focusRequester(contentFocusRequester)
                    } else {
                        Modifier
                    },
                )
                .then(
                    if (restoreUpToTab) {
                        Modifier.restoreCategoryFocusOnLeft(upFocusRequester)
                    } else {
                        Modifier
                    },
                ),
        )
        val hint = stringResource(Res.string.settings_yani_application_token_hint)
        val linkStyle = SpanStyle(
            color = MaterialTheme.colorScheme.primary,
            textDecoration = TextDecoration.Underline,
        )
        Text(
            text = buildAnnotatedString {
                append(hint)
                addUrlHighlights(hint, linkStyle)
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (canReset) {
            DetailsButtonOrderResetRow(
                label = stringResource(Res.string.settings_yani_application_token_reset),
                hint = stringResource(Res.string.settings_yani_application_token_reset_hint),
                onReset = onReset,
                modifier = if (restoreUpToTab) {
                    Modifier.restoreCategoryFocusOnLeft(upFocusRequester)
                } else {
                    Modifier
                },
            )
        }
    }
}
