package su.afk.yummy.tv.feature.account.ui.mobile.profileedit.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.domain.account.model.ProfileListPrivacy
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.profile_edit_lists_privacy
import su.afk.yummy.tv.feature.account.resources.profile_edit_notifications
import su.afk.yummy.tv.feature.account.resources.profile_edit_notify_telegram
import su.afk.yummy.tv.feature.account.resources.profile_edit_notify_vk
import su.afk.yummy.tv.feature.account.resources.profile_edit_privacy
import su.afk.yummy.tv.feature.account.resources.profile_edit_show_discord
import su.afk.yummy.tv.feature.account.resources.profile_edit_show_shikimori
import su.afk.yummy.tv.feature.account.resources.profile_edit_show_telegram
import su.afk.yummy.tv.feature.account.resources.profile_edit_show_vk
import su.afk.yummy.tv.feature.account.ui.common.android.utils.label
import su.afk.yummy.tv.feature.account.ui.mobile.account.utils.label
import su.afk.yummy.tv.feature.account.ui.mobile.view.common.AccountMobileSurfacePanel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProfilePrivacySection(
    listPrivacy: ProfileListPrivacy,
    showShikimori: Boolean,
    showTelegram: Boolean,
    showVk: Boolean,
    showDiscord: Boolean,
    notifyTelegram: Boolean,
    notifyVk: Boolean,
    enabled: Boolean,
    onListPrivacyChanged: (ProfileListPrivacy) -> Unit,
    onShowShikimoriChanged: (Boolean) -> Unit,
    onShowTelegramChanged: (Boolean) -> Unit,
    onShowVkChanged: (Boolean) -> Unit,
    onShowDiscordChanged: (Boolean) -> Unit,
    onNotifyTelegramChanged: (Boolean) -> Unit,
    onNotifyVkChanged: (Boolean) -> Unit,
) {
    AccountMobileSurfacePanel {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                stringResource(Res.string.profile_edit_privacy),
                style = MaterialTheme.typography.titleMedium,
            )
            var expanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { if (enabled) expanded = it },
            ) {
                OutlinedTextField(
                    shape = MaterialTheme.shapes.large,
                    value = listPrivacy.label(),
                    onValueChange = {},
                    readOnly = true,
                    enabled = enabled,
                    modifier = Modifier
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth(),
                    label = { Text(stringResource(Res.string.profile_edit_lists_privacy)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                )
                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    ProfileListPrivacy.entries.forEach { value ->
                        DropdownMenuItem(
                            text = { Text(value.label()) },
                            onClick = {
                                expanded = false
                                onListPrivacyChanged(value)
                            },
                        )
                    }
                }
            }
            ProfileSwitch(
                Res.string.profile_edit_show_shikimori,
                showShikimori,
                enabled,
                onShowShikimoriChanged,
            )
            ProfileSwitch(
                Res.string.profile_edit_show_telegram,
                showTelegram,
                enabled,
                onShowTelegramChanged,
            )
            ProfileSwitch(Res.string.profile_edit_show_vk, showVk, enabled, onShowVkChanged)
            ProfileSwitch(
                Res.string.profile_edit_show_discord,
                showDiscord,
                enabled,
                onShowDiscordChanged,
            )
            Text(
                stringResource(Res.string.profile_edit_notifications),
                style = MaterialTheme.typography.titleSmall,
            )
            ProfileSwitch(
                Res.string.profile_edit_notify_telegram,
                notifyTelegram,
                enabled,
                onNotifyTelegramChanged,
            )
            ProfileSwitch(Res.string.profile_edit_notify_vk, notifyVk, enabled, onNotifyVkChanged)
        }
    }
}

@Composable
private fun ProfileSwitch(
    labelRes: StringResource,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(stringResource(labelRes), modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}
