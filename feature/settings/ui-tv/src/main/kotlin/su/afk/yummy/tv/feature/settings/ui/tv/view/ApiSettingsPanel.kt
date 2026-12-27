package su.afk.yummy.tv.feature.settings.ui.tv.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import su.afk.yummy.tv.core.designsystem.dialog.TvAlertDialog
import su.afk.yummy.tv.core.designsystem.focus.TvDialogButton
import su.afk.yummy.tv.core.designsystem.focus.rememberTvTextFieldEditing
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.core.designsystem.focus.tvTextFieldEditing
import su.afk.yummy.tv.core.designsystem.focus.tvWholeItemBringIntoView
import su.afk.yummy.tv.core.designsystem.ui.resources.Res as CoreRes
import su.afk.yummy.tv.core.designsystem.ui.resources.common_cancel
import su.afk.yummy.tv.core.designsystem.utils.addUrlHighlights
import su.afk.yummy.tv.core.model.settings.YaniApiQuota
import su.afk.yummy.tv.feature.settings.model.YaniDevAppsSectionState
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_yani_application_token_auto_create
import su.afk.yummy.tv.feature.settings.resources.settings_yani_application_token_auto_create_confirm_action
import su.afk.yummy.tv.feature.settings.resources.settings_yani_application_token_auto_create_confirm_message
import su.afk.yummy.tv.feature.settings.resources.settings_yani_application_token_auto_create_confirm_title
import su.afk.yummy.tv.feature.settings.resources.settings_yani_application_token_auto_create_error
import su.afk.yummy.tv.feature.settings.resources.settings_yani_application_token_auto_create_hint
import su.afk.yummy.tv.feature.settings.resources.settings_yani_application_token_auto_creating
import su.afk.yummy.tv.feature.settings.resources.settings_yani_application_token_hint
import su.afk.yummy.tv.feature.settings.resources.settings_yani_application_token_label
import su.afk.yummy.tv.feature.settings.resources.settings_yani_application_token_placeholder
import su.afk.yummy.tv.feature.settings.resources.settings_yani_application_token_quota_label
import su.afk.yummy.tv.feature.settings.resources.settings_yani_application_token_quota_value
import su.afk.yummy.tv.feature.settings.ui.tv.utils.restoreCategoryFocusOnLeft
import su.afk.yummy.tv.feature.settings.utils.formatQuotaCount
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.color

@Composable
internal fun ApiSettingsPanel(
    token: String,
    quota: YaniApiQuota? = null,
    upFocusRequester: FocusRequester,
    contentFocusRequester: FocusRequester? = null,
    restoreUpToTab: Boolean = true,
    canAutoCreate: Boolean = false,
    isAutoCreating: Boolean = false,
    autoCreateError: String? = null,
    devAppsSection: YaniDevAppsSectionState = YaniDevAppsSectionState(),
    onTokenChanged: (String) -> Unit,
    onAutoCreate: () -> Unit = {},
    onToggleDevApps: () -> Unit = {},
    onRefreshDevApps: () -> Unit = {},
    onApplyDevApp: (Int) -> Unit = {},
    onDeleteDevApp: (Int) -> Unit = {},
) {
    var showAutoCreateConfirm by remember { mutableStateOf(false) }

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
        quota?.let { q ->
            val progress = (q.remaining.toFloat() / q.limit.toFloat()).coerceIn(0f, 1f)
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(Res.string.settings_yani_application_token_quota_label),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(
                            Res.string.settings_yani_application_token_quota_value,
                            q.remaining.formatQuotaCount(),
                            q.limit.formatQuotaCount(),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        if (canAutoCreate) {
            TvApiActionRow(
                icon = Icons.Filled.AutoFixHigh,
                label = stringResource(
                    if (isAutoCreating) {
                        Res.string.settings_yani_application_token_auto_creating
                    } else {
                        Res.string.settings_yani_application_token_auto_create
                    },
                ),
                hint = stringResource(Res.string.settings_yani_application_token_auto_create_hint),
                isLoading = isAutoCreating,
                enabled = !isAutoCreating,
                onClick = { showAutoCreateConfirm = true },
                modifier = if (restoreUpToTab) {
                    Modifier.restoreCategoryFocusOnLeft(upFocusRequester)
                } else {
                    Modifier
                },
            )
        }
        autoCreateError?.let { error ->
            Text(
                text = error.ifBlank { stringResource(Res.string.settings_yani_application_token_auto_create_error) },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        if (canAutoCreate) {
            TvYaniDevAppsSection(
                section = devAppsSection,
                upFocusRequester = upFocusRequester,
                restoreUpToTab = restoreUpToTab,
                onToggle = onToggleDevApps,
                onRefresh = onRefreshDevApps,
                onApply = onApplyDevApp,
                onDelete = onDeleteDevApp,
            )
        }
    }

    if (showAutoCreateConfirm) {
        val confirmFocusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) { requestFocusUntilTimeout(confirmFocusRequester) }
        TvAlertDialog(
            onDismissRequest = { showAutoCreateConfirm = false },
            title = { Text(stringResource(Res.string.settings_yani_application_token_auto_create_confirm_title)) },
            text = { Text(stringResource(Res.string.settings_yani_application_token_auto_create_confirm_message)) },
            buttons = {
                TvDialogButton(onClick = { showAutoCreateConfirm = false }) {
                    Text(stringResource(CoreRes.string.common_cancel))
                }
                TvDialogButton(
                    onClick = {
                        showAutoCreateConfirm = false
                        onAutoCreate()
                    },
                    modifier = Modifier.focusRequester(confirmFocusRequester),
                ) {
                    Text(stringResource(Res.string.settings_yani_application_token_auto_create_confirm_action))
                }
            },
        )
    }
}
