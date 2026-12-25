package su.afk.yummy.tv.feature.account.ui.mobile.profileedit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseScreen
import su.afk.yummy.tv.core.designsystem.mobile.MobileAlertDialog
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileTopBar
import su.afk.yummy.tv.core.designsystem.mobile.layout.mobileContentMaxWidth
import su.afk.yummy.tv.core.designsystem.mobile.state.MobileMessage
import su.afk.yummy.tv.core.designsystem.mvi.collectAsEffect
import su.afk.yummy.tv.core.designsystem.platform.rememberPlatformShowToast
import su.afk.yummy.tv.core.designsystem.ui.resources.Res as CoreRes
import su.afk.yummy.tv.core.designsystem.ui.resources.common_cancel
import su.afk.yummy.tv.core.designsystem.ui.resources.common_delete
import su.afk.yummy.tv.core.designsystem.ui.resources.common_retry
import su.afk.yummy.tv.domain.account.model.ProfileImageKind
import su.afk.yummy.tv.feature.account.ui.mobile.account.model.PasskeyCredentialOutcome
import su.afk.yummy.tv.feature.account.ui.mobile.account.utils.isPasskeySupportedOnDevice
import su.afk.yummy.tv.feature.account.ui.mobile.account.utils.label
import su.afk.yummy.tv.feature.account.ui.mobile.account.utils.rememberPasskeyCreator
import su.afk.yummy.tv.feature.account.ui.mobile.profileedit.utils.messageRes
import su.afk.yummy.tv.feature.account.ui.mobile.profileedit.view.LinkedAccountsSection
import su.afk.yummy.tv.feature.account.ui.mobile.profileedit.view.ProfileMainSection
import su.afk.yummy.tv.feature.account.ui.mobile.profileedit.view.ProfileMediaSection
import su.afk.yummy.tv.feature.account.ui.mobile.profileedit.view.ProfilePasskeySection
import su.afk.yummy.tv.feature.account.ui.mobile.profileedit.view.ProfilePasswordSection
import su.afk.yummy.tv.feature.account.ui.mobile.profileedit.view.ProfilePrivacySection
import su.afk.yummy.tv.feature.account.ui.mobile.profileedit.view.ProfileSaveButton
import su.afk.yummy.tv.feature.account.ui.mobile.profileedit.view.rememberProfileImagePickerHost
import su.afk.yummy.tv.feature.account.ui.mobile.view.common.AccountMobileLoadingIndicator
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.profile_delete_image_message
import su.afk.yummy.tv.feature.account.resources.profile_delete_image_title
import su.afk.yummy.tv.feature.account.resources.profile_edit_load_error
import su.afk.yummy.tv.feature.account.resources.profile_edit_title
import su.afk.yummy.tv.feature.account.resources.profile_image_prepare_failed
import su.afk.yummy.tv.feature.account.resources.profile_unlink_account
import su.afk.yummy.tv.feature.account.resources.profile_unlink_confirm_message
import su.afk.yummy.tv.feature.account.resources.profile_unlink_confirm_title
import su.afk.yummy.tv.feature.account.profileedit.ProfileEditState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileEditMobileScreen(
    state: ProfileEditState.State,
    effect: Flow<ProfileEditState.Effect>,
    onEvent: (ProfileEditState.Event) -> Unit,
) {
    val showToast = rememberPlatformShowToast()
    val createPasskey = rememberPasskeyCreator()
    val scope = rememberCoroutineScope()
    var deleteImageKind by remember { mutableStateOf<ProfileImageKind?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    val imagePrepareFailedText = stringResource(Res.string.profile_image_prepare_failed)
    val pickImage = rememberProfileImagePickerHost(
        onImagePrepared = { kind, bytes, previewUri ->
            onEvent(ProfileEditState.Event.ImageSelected(kind, bytes, previewUri))
        },
        onPrepareFailed = {
            showToast(imagePrepareFailedText)
        },
    )

    effect.collectAsEffect { event ->
        when (event) {
            is ProfileEditState.Effect.Message -> {
                showToast(getString(event.type.messageRes()))
            }

            is ProfileEditState.Effect.LaunchPasskeyCreation -> {
                scope.launch {
                    when (val outcome = createPasskey(event.requestJson)) {
                        is PasskeyCredentialOutcome.Success -> onEvent(
                            ProfileEditState.Event.PasskeyCreatedOnDevice(outcome.responseJson),
                        )

                        PasskeyCredentialOutcome.Cancelled ->
                            onEvent(ProfileEditState.Event.PasskeyCreationCancelled)

                        is PasskeyCredentialOutcome.Failed ->
                            onEvent(ProfileEditState.Event.PasskeyCreationClientFailed(outcome.error))
                    }
                }
            }
        }
    }

    BaseScreen(
        isScroll = false,
        contentModifier = Modifier.navigationBarsPadding(),
        customTopBar = {
            MobileTopBar(
                title = stringResource(Res.string.profile_edit_title),
                onBack = { onEvent(ProfileEditState.Event.BackSelected) },
            )
        },
    ) {
        when {
            state.isLoading -> AccountMobileLoadingIndicator()
            state.hasLoadError -> MobileMessage(
                title = stringResource(Res.string.profile_edit_load_error),
                description = state.loadErrorDetails,
                icon = Icons.Default.PersonOff,
                actionLabel = stringResource(CoreRes.string.common_retry),
                onAction = { onEvent(ProfileEditState.Event.RetrySelected) },
            )

            else -> Box(
                modifier = Modifier
                    .mobileContentMaxWidth()
                    .fillMaxSize()
                    .imePadding(),
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item(key = "media") {
                        ProfileMediaSection(
                            avatarUrl = state.pendingAvatarPreview ?: state.avatarUrl,
                            bannerUrl = state.pendingBannerPreview ?: state.bannerUrl,
                            enabled = !state.isImageLoading,
                            onPick = pickImage,
                            onDelete = { deleteImageKind = it },
                        )
                    }
                    item(key = "main") {
                        ProfileMainSection(
                            nickname = state.nickname,
                            about = state.about,
                            birthDate = state.birthDate,
                            sex = state.sex,
                            enabled = !state.isSaving,
                            onAboutChanged = { onEvent(ProfileEditState.Event.AboutChanged(it)) },
                            onBirthDateClick = { showDatePicker = true },
                            onSexChanged = { onEvent(ProfileEditState.Event.SexChanged(it)) },
                        )
                    }
                    item(key = "privacy") {
                        ProfilePrivacySection(
                            listPrivacy = state.listPrivacy,
                            showShikimori = state.showShikimori,
                            showTelegram = state.showTelegram,
                            showVk = state.showVk,
                            showDiscord = state.showDiscord,
                            notifyTelegram = state.notifyTelegram,
                            notifyVk = state.notifyVk,
                            enabled = !state.isSaving,
                            onListPrivacyChanged = {
                                onEvent(
                                    ProfileEditState.Event.ListPrivacyChanged(
                                        it,
                                    ),
                                )
                            },
                            onShowShikimoriChanged = {
                                onEvent(
                                    ProfileEditState.Event.ShowShikimoriChanged(
                                        it,
                                    ),
                                )
                            },
                            onShowTelegramChanged = {
                                onEvent(
                                    ProfileEditState.Event.ShowTelegramChanged(
                                        it,
                                    ),
                                )
                            },
                            onShowVkChanged = { onEvent(ProfileEditState.Event.ShowVkChanged(it)) },
                            onShowDiscordChanged = {
                                onEvent(
                                    ProfileEditState.Event.ShowDiscordChanged(
                                        it,
                                    ),
                                )
                            },
                            onNotifyTelegramChanged = {
                                onEvent(
                                    ProfileEditState.Event.NotifyTelegramChanged(
                                        it,
                                    ),
                                )
                            },
                            onNotifyVkChanged = { onEvent(ProfileEditState.Event.NotifyVkChanged(it)) },
                        )
                    }
                    item(key = "password") {
                        ProfilePasswordSection(
                            oldPassword = state.oldPassword,
                            newPassword = state.newPassword,
                            confirmPassword = state.confirmPassword,
                            isSaving = state.isPasswordSaving,
                            validationError = state.passwordValidationError,
                            onOldPasswordChanged = {
                                onEvent(
                                    ProfileEditState.Event.OldPasswordChanged(
                                        it,
                                    ),
                                )
                            },
                            onNewPasswordChanged = {
                                onEvent(
                                    ProfileEditState.Event.NewPasswordChanged(
                                        it,
                                    ),
                                )
                            },
                            onConfirmPasswordChanged = {
                                onEvent(
                                    ProfileEditState.Event.ConfirmPasswordChanged(
                                        it,
                                    ),
                                )
                            },
                            onSave = { onEvent(ProfileEditState.Event.ChangePasswordSelected) },
                        )
                    }
                    if (state.showPasskeyAuth && isPasskeySupportedOnDevice()) {
                        item(key = "passkeys") {
                            ProfilePasskeySection(
                                isCreating = state.isPasskeyCreating,
                                onCreatePasskey = { onEvent(ProfileEditState.Event.CreatePasskeySelected) },
                            )
                        }
                    }
                    item(key = "linked_accounts") {
                        LinkedAccountsSection(
                            linkedAccounts = state.linkedAccounts,
                            unlinkingAccount = state.unlinkingAccount,
                            onUnlink = { onEvent(ProfileEditState.Event.UnlinkAccountSelected(it)) },
                        )
                    }
                }
                ProfileSaveButton(
                    visible = state.hasChanges,
                    isSaving = state.isSaving,
                    onClick = { onEvent(ProfileEditState.Event.SaveSelected) },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }

    deleteImageKind?.let { kind ->
        MobileAlertDialog(
            onDismissRequest = { deleteImageKind = null },
            title = { Text(stringResource(Res.string.profile_delete_image_title)) },
            confirmText = stringResource(CoreRes.string.common_delete),
            onConfirm = {
                deleteImageKind = null
                onEvent(ProfileEditState.Event.DeleteImageSelected(kind))
            },
            dismissText = stringResource(CoreRes.string.common_cancel),
            onDismiss = { deleteImageKind = null },
            content = { Text(stringResource(Res.string.profile_delete_image_message)) },
        )
    }

    state.pendingUnlinkAccount?.let { provider ->
        MobileAlertDialog(
            onDismissRequest = { onEvent(ProfileEditState.Event.UnlinkAccountDismissed) },
            title = {
                Text(
                    stringResource(
                        Res.string.profile_unlink_confirm_title,
                        provider.label(),
                    ),
                )
            },
            confirmText = stringResource(Res.string.profile_unlink_account),
            onConfirm = { onEvent(ProfileEditState.Event.UnlinkAccountConfirmed) },
            confirmEnabled = state.unlinkingAccount == null,
            dismissText = stringResource(CoreRes.string.common_cancel),
            onDismiss = { onEvent(ProfileEditState.Event.UnlinkAccountDismissed) },
            dismissEnabled = state.unlinkingAccount == null,
            content = { Text(stringResource(Res.string.profile_unlink_confirm_message)) },
        )
    }

    if (showDatePicker) {
        val initialMillis = remember(state.birthDate) {
            parseIsoDateToUtcMillis(state.birthDate)
        }
        val dateState = androidx.compose.material3.rememberDatePickerState(
            initialSelectedDateMillis = initialMillis,
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dateState.selectedDateMillis?.let { millis ->
                        onEvent(ProfileEditState.Event.BirthDateChanged(formatUtcMillisToIsoDate(millis)))
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(CoreRes.string.common_cancel))
                }
            },
        ) { DatePicker(state = dateState) }
    }
}

private fun parseIsoDateToUtcMillis(isoDate: String): Long? {
    val parts = isoDate.split("-")
    if (parts.size != 3) return null
    val y = parts[0].toLongOrNull() ?: return null
    val m = parts[1].toLongOrNull() ?: return null
    val d = parts[2].toLongOrNull() ?: return null
    if (m !in 1..12 || d !in 1..31) return null
    val adjY = if (m <= 2) y - 1L else y
    val era = (if (adjY >= 0) adjY else adjY - 399L) / 400L
    val yoe = adjY - era * 400L
    val doy = (153L * (m + if (m > 2) -3L else 9L) + 2L) / 5L + d - 1L
    val doe = yoe * 365L + yoe / 4L - yoe / 100L + doy
    val epochDay = era * 146097L + doe - 719468L
    return epochDay * 86_400_000L
}

private fun formatUtcMillisToIsoDate(millis: Long): String {
    var epochDay = millis / 86_400_000L
    if (millis < 0L && millis % 86_400_000L != 0L) epochDay--
    val z = epochDay + 719468L
    val era = (if (z >= 0) z else z - 146096L) / 146097L
    val doe = z - era * 146097L
    val yoe = (doe - doe / 1460L + doe / 36524L - doe / 146096L) / 365L
    val y = yoe + era * 400L
    val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
    val mp = (5L * doy + 2L) / 153L
    val d = (doy - (153L * mp + 2L) / 5L + 1L).toInt()
    val m = (mp + if (mp < 10L) 3L else -9L).toInt()
    val year = (y + if (m <= 2) 1L else 0L).toInt()
    val yStr = year.toString().padStart(4, '0')
    val mStr = m.toString().padStart(2, '0')
    val dStr = d.toString().padStart(2, '0')
    return "$yStr-$mStr-$dStr"
}
