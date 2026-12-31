package su.afk.yummy.tv.feature.account.ui.desktop.profileedit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.domain.account.model.ProfileImageKind
import su.afk.yummy.tv.domain.account.model.ProfileListPrivacy
import su.afk.yummy.tv.domain.account.model.UserProfileSex
import su.afk.yummy.tv.feature.account.profileedit.ProfileEditState
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.profile_change_password
import su.afk.yummy.tv.feature.account.resources.profile_confirm_password
import su.afk.yummy.tv.feature.account.resources.profile_delete_image_confirm
import su.afk.yummy.tv.feature.account.resources.profile_delete_image_message
import su.afk.yummy.tv.feature.account.resources.profile_delete_image_title
import su.afk.yummy.tv.feature.account.resources.profile_edit_about
import su.afk.yummy.tv.feature.account.resources.profile_edit_birth_date
import su.afk.yummy.tv.feature.account.resources.profile_edit_cancel
import su.afk.yummy.tv.feature.account.resources.profile_edit_choose_avatar
import su.afk.yummy.tv.feature.account.resources.profile_edit_choose_banner
import su.afk.yummy.tv.feature.account.resources.profile_edit_choose_image_dialog
import su.afk.yummy.tv.feature.account.resources.profile_edit_image_filter
import su.afk.yummy.tv.feature.account.resources.profile_edit_images
import su.afk.yummy.tv.feature.account.resources.profile_edit_load_error
import su.afk.yummy.tv.feature.account.resources.profile_edit_main
import su.afk.yummy.tv.feature.account.resources.profile_edit_notifications
import su.afk.yummy.tv.feature.account.resources.profile_edit_notify_telegram
import su.afk.yummy.tv.feature.account.resources.profile_edit_notify_vk
import su.afk.yummy.tv.feature.account.resources.profile_edit_password
import su.afk.yummy.tv.feature.account.resources.profile_edit_privacy
import su.afk.yummy.tv.feature.account.resources.profile_edit_save
import su.afk.yummy.tv.feature.account.resources.profile_edit_show_discord
import su.afk.yummy.tv.feature.account.resources.profile_edit_show_shikimori
import su.afk.yummy.tv.feature.account.resources.profile_edit_show_telegram
import su.afk.yummy.tv.feature.account.resources.profile_edit_show_vk
import su.afk.yummy.tv.feature.account.resources.profile_edit_title
import su.afk.yummy.tv.feature.account.resources.profile_edit_visibility
import su.afk.yummy.tv.feature.account.resources.profile_linked_accounts
import su.afk.yummy.tv.feature.account.resources.profile_linked_accounts_empty
import su.afk.yummy.tv.feature.account.resources.profile_new_password
import su.afk.yummy.tv.feature.account.resources.profile_old_password
import su.afk.yummy.tv.feature.account.resources.profile_password_validation_error
import su.afk.yummy.tv.feature.account.resources.profile_unlink_account
import su.afk.yummy.tv.feature.account.resources.profile_unlink_confirm_message
import su.afk.yummy.tv.feature.account.resources.profile_unlink_confirm_title
import su.afk.yummy.tv.feature.account.ui.desktop.profileedit.utils.chooseProfileImage
import su.afk.yummy.tv.feature.account.ui.desktop.profileedit.utils.messageResource
import su.afk.yummy.tv.feature.account.ui.desktop.profileedit.utils.privacyLabel
import su.afk.yummy.tv.feature.account.ui.desktop.profileedit.utils.providerLabel
import su.afk.yummy.tv.feature.account.ui.desktop.profileedit.utils.sexLabel
import su.afk.yummy.tv.feature.account.ui.desktop.profileedit.view.ToggleRow
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes

@Composable
fun ProfileEditDesktopScreen(
    state: ProfileEditState.State,
    effect: Flow<ProfileEditState.Effect>,
    onEvent: (ProfileEditState.Event) -> Unit,
) {
    var notice by remember { mutableStateOf<ProfileEditState.MessageType?>(null) }
    var imageToDelete by remember { mutableStateOf<ProfileImageKind?>(null) }
    val imageDialogTitle = stringResource(Res.string.profile_edit_choose_image_dialog)
    val imageFilter = stringResource(Res.string.profile_edit_image_filter)
    LaunchedEffect(effect) {
        effect.collect { event ->
            if (event is ProfileEditState.Effect.Message) notice = event.type
        }
    }
    state.pendingUnlinkAccount?.let { provider ->
        AlertDialog(
            onDismissRequest = { onEvent(ProfileEditState.Event.UnlinkAccountDismissed) },
            title = {
                Text(stringResource(Res.string.profile_unlink_confirm_title, stringResource(providerLabel(provider))))
            },
            text = { Text(stringResource(Res.string.profile_unlink_confirm_message)) },
            confirmButton = {
                TextButton(
                    onClick = { onEvent(ProfileEditState.Event.UnlinkAccountConfirmed) },
                    enabled =
                    state.unlinkingAccount == null,
                ) {
                    Text(stringResource(Res.string.profile_unlink_account))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { onEvent(ProfileEditState.Event.UnlinkAccountDismissed) },
                    enabled =
                    state.unlinkingAccount == null,
                ) { Text(stringResource(Res.string.profile_edit_cancel)) }
            },
        )
    }
    imageToDelete?.let { kind ->
        AlertDialog(
            onDismissRequest = { imageToDelete = null },
            title = { Text(stringResource(Res.string.profile_delete_image_title)) },
            text = { Text(stringResource(Res.string.profile_delete_image_message)) },
            confirmButton = {
                TextButton(onClick = {
                    onEvent(ProfileEditState.Event.DeleteImageSelected(kind))
                    imageToDelete = null
                }) { Text(stringResource(Res.string.profile_delete_image_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { imageToDelete = null }) { Text(stringResource(Res.string.profile_edit_cancel)) }
            },
        )
    }
    BaseDesktopScreen(
        isLoading = state.isLoading,
        isEmpty = false,
        error = if (state.hasLoadError) stringResource(Res.string.profile_edit_load_error) else null,
        onRetry = { onEvent(ProfileEditState.Event.RetrySelected) },
        topBar = {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = {
                        onEvent(ProfileEditState.Event.BackSelected)
                    }, modifier = Modifier.testTag("profileEditBack")) {
                        Text(stringResource(DesktopRes.string.desktop_back))
                    }
                    Text(stringResource(Res.string.profile_edit_title), style = MaterialTheme.typography.headlineSmall)
                }
                notice?.let { Text(stringResource(messageResource(it)), color = MaterialTheme.colorScheme.primary) }
            }
        },
    ) {
        LazyColumn(
            Modifier.fillMaxSize().padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(stringResource(Res.string.profile_edit_main), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(Res.string.profile_edit_images), style = MaterialTheme.typography.titleMedium)
                val avatarPreview = state.pendingAvatarPreview ?: state.avatarUrl
                avatarPreview?.let {
                    AsyncImage(
                        model = it,
                        contentDescription = null,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        chooseProfileImage(ProfileImageKind.AVATAR, onEvent, imageDialogTitle, imageFilter)
                    }, enabled = !state.isImageLoading) {
                        Text(stringResource(Res.string.profile_edit_choose_avatar))
                    }
                    if (state.avatarUrl != null) {
                        OutlinedButton(onClick = {
                            imageToDelete = ProfileImageKind.AVATAR
                        }, enabled = !state.isImageLoading) {
                            Text(stringResource(Res.string.profile_delete_image_confirm))
                        }
                    }
                }
                val bannerPreview = state.pendingBannerPreview ?: state.bannerUrl
                bannerPreview?.let {
                    AsyncImage(
                        model = it,
                        contentDescription = null,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        chooseProfileImage(ProfileImageKind.BANNER, onEvent, imageDialogTitle, imageFilter)
                    }, enabled = !state.isImageLoading) {
                        Text(stringResource(Res.string.profile_edit_choose_banner))
                    }
                    if (state.bannerUrl != null) {
                        OutlinedButton(onClick = {
                            imageToDelete = ProfileImageKind.BANNER
                        }, enabled = !state.isImageLoading) {
                            Text(stringResource(Res.string.profile_delete_image_confirm))
                        }
                    }
                }
                if (state.isImageLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = state.about,
                    onValueChange = { onEvent(ProfileEditState.Event.AboutChanged(it)) },
                    modifier = Modifier.fillMaxWidth().testTag("profileEditAbout"),
                    label = { Text(stringResource(Res.string.profile_edit_about)) },
                    minLines = 3,
                )
                OutlinedTextField(
                    value = state.birthDate,
                    onValueChange = { onEvent(ProfileEditState.Event.BirthDateChanged(it)) },
                    modifier = Modifier.fillMaxWidth().testTag("profileEditBirthDate"),
                    label = { Text(stringResource(Res.string.profile_edit_birth_date)) },
                    singleLine = true,
                )
                Text(stringResource(Res.string.profile_edit_privacy), style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ProfileListPrivacy.entries.forEach { privacy ->
                        FilterChip(
                            selected = state.listPrivacy == privacy,
                            onClick = { onEvent(ProfileEditState.Event.ListPrivacyChanged(privacy)) },
                            label = { Text(stringResource(privacyLabel(privacy))) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    UserProfileSex.entries.forEach { sex ->
                        FilterChip(
                            selected = state.sex == sex,
                            onClick = { onEvent(ProfileEditState.Event.SexChanged(sex)) },
                            label = { Text(stringResource(sexLabel(sex))) },
                        )
                    }
                }
            }
            item {
                Text(stringResource(Res.string.profile_edit_visibility), style = MaterialTheme.typography.titleLarge)
                ToggleRow(stringResource(Res.string.profile_edit_show_shikimori), state.showShikimori) {
                    onEvent(ProfileEditState.Event.ShowShikimoriChanged(it))
                }
                ToggleRow(stringResource(Res.string.profile_edit_show_telegram), state.showTelegram) {
                    onEvent(ProfileEditState.Event.ShowTelegramChanged(it))
                }
                ToggleRow(stringResource(Res.string.profile_edit_show_vk), state.showVk) {
                    onEvent(ProfileEditState.Event.ShowVkChanged(it))
                }
                ToggleRow(stringResource(Res.string.profile_edit_show_discord), state.showDiscord) {
                    onEvent(ProfileEditState.Event.ShowDiscordChanged(it))
                }
                Text(
                    stringResource(Res.string.profile_edit_notifications),
                    style = MaterialTheme.typography.titleMedium,
                )
                ToggleRow(stringResource(Res.string.profile_edit_notify_telegram), state.notifyTelegram) {
                    onEvent(ProfileEditState.Event.NotifyTelegramChanged(it))
                }
                ToggleRow(stringResource(Res.string.profile_edit_notify_vk), state.notifyVk) {
                    onEvent(ProfileEditState.Event.NotifyVkChanged(it))
                }
            }
            item {
                Button(onClick = {
                    onEvent(ProfileEditState.Event.SaveSelected)
                }, enabled = state.hasChanges && !state.isSaving, modifier = Modifier.testTag("saveProfileEdit")) {
                    Text(stringResource(Res.string.profile_edit_save))
                }
                if (state.isSaving) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            item {
                Text(stringResource(Res.string.profile_edit_password), style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(value = state.oldPassword, onValueChange = {
                    onEvent(ProfileEditState.Event.OldPasswordChanged(it))
                }, label = {
                    Text(stringResource(Res.string.profile_old_password))
                }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                OutlinedTextField(value = state.newPassword, onValueChange = {
                    onEvent(ProfileEditState.Event.NewPasswordChanged(it))
                }, label = {
                    Text(stringResource(Res.string.profile_new_password))
                }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                OutlinedTextField(value = state.confirmPassword, onValueChange = {
                    onEvent(ProfileEditState.Event.ConfirmPasswordChanged(it))
                }, label = {
                    Text(stringResource(Res.string.profile_confirm_password))
                }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                if (state.passwordValidationError) {
                    Text(
                        stringResource(Res.string.profile_password_validation_error),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Button(onClick = {
                    onEvent(ProfileEditState.Event.ChangePasswordSelected)
                }, enabled = !state.isPasswordSaving, modifier = Modifier.testTag("changeProfilePassword")) {
                    Text(stringResource(Res.string.profile_change_password))
                }
            }
            item {
                Text(stringResource(Res.string.profile_linked_accounts), style = MaterialTheme.typography.titleLarge)
                if (state.linkedAccounts.isEmpty()) {
                    Text(stringResource(Res.string.profile_linked_accounts_empty))
                } else {
                    state.linkedAccounts.forEach { provider ->
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(stringResource(providerLabel(provider)))
                            OutlinedButton(
                                onClick = { onEvent(ProfileEditState.Event.UnlinkAccountSelected(provider)) },
                                enabled = state.unlinkingAccount == null,
                                modifier = Modifier.testTag("unlink-${provider.apiValue}"),
                            ) { Text(stringResource(Res.string.profile_unlink_account)) }
                        }
                    }
                }
            }
        }
    }
}
