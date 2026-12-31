package su.afk.yummy.tv.feature.settings.ui.mobile.view.category

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.mobile.MobileAlertDialog
import su.afk.yummy.tv.core.designsystem.ui.resources.common_cancel
import su.afk.yummy.tv.core.designsystem.utils.addUrlLinks
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_yani_application_token_auto_create
import su.afk.yummy.tv.feature.settings.resources.settings_yani_application_token_auto_create_confirm_action
import su.afk.yummy.tv.feature.settings.resources.settings_yani_application_token_auto_create_confirm_message
import su.afk.yummy.tv.feature.settings.resources.settings_yani_application_token_auto_create_confirm_title
import su.afk.yummy.tv.feature.settings.resources.settings_yani_application_token_auto_create_error
import su.afk.yummy.tv.feature.settings.resources.settings_yani_application_token_auto_creating
import su.afk.yummy.tv.feature.settings.resources.settings_yani_application_token_hint
import su.afk.yummy.tv.feature.settings.resources.settings_yani_application_token_label
import su.afk.yummy.tv.feature.settings.resources.settings_yani_application_token_placeholder
import su.afk.yummy.tv.feature.settings.resources.settings_yani_application_token_quota_label
import su.afk.yummy.tv.feature.settings.resources.settings_yani_application_token_quota_value
import su.afk.yummy.tv.feature.settings.resources.settings_yani_passkey_auth_hint
import su.afk.yummy.tv.feature.settings.resources.settings_yani_passkey_auth_label
import su.afk.yummy.tv.feature.settings.ui.mobile.view.SettingsMobileSection
import su.afk.yummy.tv.feature.settings.ui.mobile.view.SettingsMobileToggleRow
import su.afk.yummy.tv.feature.settings.ui.mobile.view.SettingsMobileYaniDevAppsSection
import su.afk.yummy.tv.feature.settings.utils.formatQuotaCount
import su.afk.yummy.tv.core.designsystem.ui.resources.Res as CoreRes
@Composable
internal fun SettingsMobileApiContent(
    state: SettingsState.State,
    onEvent: (SettingsState.Event) -> Unit,
) {
    var showAutoCreateConfirm by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        SettingsMobileSection {
            OutlinedTextField(
                shape = MaterialTheme.shapes.large,
                value = state.yaniApplicationToken,
                onValueChange = { onEvent(SettingsState.Event.YaniApplicationTokenChanged(it)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                label = { Text(stringResource(Res.string.settings_yani_application_token_label)) },
                placeholder = { Text(stringResource(Res.string.settings_yani_application_token_placeholder)) },
                supportingText = {
                    val hint = stringResource(Res.string.settings_yani_application_token_hint)
                    val linkStyle = SpanStyle(
                        color = MaterialTheme.colorScheme.primary,
                        textDecoration = TextDecoration.Underline,
                    )
                    Text(
                        buildAnnotatedString {
                            append(hint)
                            addUrlLinks(hint, linkStyle)
                        },
                    )
                },
            )
            state.yaniApiQuota?.let { quota ->
                val progress = (quota.remaining.toFloat() / quota.limit.toFloat()).coerceIn(0f, 1f)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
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
                                quota.remaining.formatQuotaCount(),
                                quota.limit.formatQuotaCount(),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            if (state.isYaniSignedIn) {
                FilledTonalButton(
                    onClick = { showAutoCreateConfirm = true },
                    enabled = !state.isCreatingYaniAppToken,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    if (state.isCreatingYaniAppToken) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(Res.string.settings_yani_application_token_auto_creating))
                    } else {
                        Icon(
                            imageVector = Icons.Filled.AutoFixHigh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(Res.string.settings_yani_application_token_auto_create))
                    }
                }
            }
            state.yaniAppTokenCreationError?.let { error ->
                Text(
                    text = error.ifBlank {
                        stringResource(Res.string.settings_yani_application_token_auto_create_error)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
        }
        if (state.isYaniSignedIn) {
            SettingsMobileYaniDevAppsSection(
                section = state.yaniDevApps,
                onToggle = { onEvent(SettingsState.Event.YaniDevAppsToggled) },
                onRefresh = { onEvent(SettingsState.Event.YaniDevAppsRefreshRequested) },
                onApply = { onEvent(SettingsState.Event.YaniDevAppApplySelected(it)) },
                onDelete = { onEvent(SettingsState.Event.YaniDevAppDeleteSelected(it)) },
            )
        }
        SettingsMobileSection {
            SettingsMobileToggleRow(
                label = stringResource(Res.string.settings_yani_passkey_auth_label),
                hint = stringResource(Res.string.settings_yani_passkey_auth_hint),
                enabled = state.yaniPasskeyAuthVisible,
                onClick = { onEvent(SettingsState.Event.YaniPasskeyAuthVisibleToggled) },
                modifier = Modifier.testTag("settings_api_passkey_auth_toggle"),
            )
        }
    }

    if (showAutoCreateConfirm) {
        MobileAlertDialog(
            onDismissRequest = { showAutoCreateConfirm = false },
            title = { Text(stringResource(Res.string.settings_yani_application_token_auto_create_confirm_title)) },
            confirmText = stringResource(Res.string.settings_yani_application_token_auto_create_confirm_action),
            onConfirm = {
                showAutoCreateConfirm = false
                onEvent(SettingsState.Event.YaniApplicationTokenAutoCreateSelected)
            },
            dismissText = stringResource(CoreRes.string.common_cancel),
            content = { Text(stringResource(Res.string.settings_yani_application_token_auto_create_confirm_message)) },
        )
    }
}
