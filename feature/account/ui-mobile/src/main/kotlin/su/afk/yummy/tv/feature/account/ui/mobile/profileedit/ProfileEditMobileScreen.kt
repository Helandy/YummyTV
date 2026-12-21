package su.afk.yummy.tv.feature.account.ui.mobile.profileedit

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource as androidStringResource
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
import su.afk.yummy.tv.domain.account.model.ProfileImageKind
import su.afk.yummy.tv.feature.account.ui.mobile.account.model.PasskeyCredentialOutcome
import su.afk.yummy.tv.feature.account.ui.mobile.account.utils.isPasskeySupportedOnDevice
import su.afk.yummy.tv.feature.account.ui.mobile.account.utils.label
import su.afk.yummy.tv.feature.account.ui.mobile.account.utils.requestPasskeyCreation
import su.afk.yummy.tv.feature.account.ui.mobile.profileedit.utils.messageRes
import su.afk.yummy.tv.feature.account.ui.mobile.profileedit.utils.prepareProfileImage
import su.afk.yummy.tv.feature.account.ui.mobile.profileedit.view.LinkedAccountsSection
import su.afk.yummy.tv.feature.account.ui.mobile.profileedit.view.ProfileImageCropDialog
import su.afk.yummy.tv.feature.account.ui.mobile.profileedit.view.ProfileMainSection
import su.afk.yummy.tv.feature.account.ui.mobile.profileedit.view.ProfileMediaSection
import su.afk.yummy.tv.feature.account.ui.mobile.profileedit.view.ProfilePasskeySection
import su.afk.yummy.tv.feature.account.ui.mobile.profileedit.view.ProfilePasswordSection
import su.afk.yummy.tv.feature.account.ui.mobile.profileedit.view.ProfilePrivacySection
import su.afk.yummy.tv.feature.account.ui.mobile.profileedit.view.ProfileSaveButton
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
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import su.afk.yummy.tv.core.designsystem.R as CoreR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileEditMobileScreen(
    state: ProfileEditState.State,
    effect: Flow<ProfileEditState.Effect>,
    onEvent: (ProfileEditState.Event) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingImageKind by remember { mutableStateOf<ProfileImageKind?>(null) }
    var cropRequest by remember { mutableStateOf<Pair<Uri, ProfileImageKind>?>(null) }
    var deleteImageKind by remember { mutableStateOf<ProfileImageKind?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            val kind = pendingImageKind
            pendingImageKind = null
            if (uri != null && kind != null) cropRequest = uri to kind
        }

    effect.collectAsEffect { event ->
        when (event) {
            is ProfileEditState.Effect.Message -> {
                Toast.makeText(context, getString(event.type.messageRes()), Toast.LENGTH_SHORT).show()
            }

            is ProfileEditState.Effect.LaunchPasskeyCreation -> {
                scope.launch {
                    when (val outcome = requestPasskeyCreation(context, event.requestJson)) {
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
                actionLabel = androidStringResource(CoreR.string.common_retry),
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
                            onPick = { kind ->
                                pendingImageKind = kind
                                picker.launch(arrayOf("image/*", "application/octet-stream"))
                            },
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

    val imagePrepareFailedText = stringResource(Res.string.profile_image_prepare_failed)
    cropRequest?.let { (uri, kind) ->
        ProfileImageCropDialog(
            uri = uri,
            kind = kind,
            onDismiss = { cropRequest = null },
            onLoadFailed = {
                cropRequest = null
                Toast.makeText(context, imagePrepareFailedText, Toast.LENGTH_SHORT).show()
            },
            onCropped = { crop ->
                cropRequest = null
                scope.launch {
                    val bytes = prepareProfileImage(context, uri, kind, crop)
                    if (bytes != null) {
                        onEvent(ProfileEditState.Event.ImageSelected(kind, bytes, uri.toString()))
                    } else {
                        Toast.makeText(
                            context,
                            imagePrepareFailedText,
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                }
            },
        )
    }

    deleteImageKind?.let { kind ->
        MobileAlertDialog(
            onDismissRequest = { deleteImageKind = null },
            title = { Text(stringResource(Res.string.profile_delete_image_title)) },
            confirmText = androidStringResource(CoreR.string.common_delete),
            onConfirm = {
                deleteImageKind = null
                onEvent(ProfileEditState.Event.DeleteImageSelected(kind))
            },
            dismissText = androidStringResource(android.R.string.cancel),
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
            dismissText = androidStringResource(android.R.string.cancel),
            onDismiss = { onEvent(ProfileEditState.Event.UnlinkAccountDismissed) },
            dismissEnabled = state.unlinkingAccount == null,
            content = { Text(stringResource(Res.string.profile_unlink_confirm_message)) },
        )
    }

    if (showDatePicker) {
        val initialMillis = remember(state.birthDate) {
            runCatching {
                LocalDate.parse(state.birthDate).atStartOfDay(ZoneOffset.UTC).toInstant()
                    .toEpochMilli()
            }
                .getOrNull()
        }
        val dateState = androidx.compose.material3.rememberDatePickerState(
            initialSelectedDateMillis = initialMillis,
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dateState.selectedDateMillis?.let { millis ->
                        val date = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        onEvent(ProfileEditState.Event.BirthDateChanged(date.toString()))
                    }
                    showDatePicker = false
                }) { Text(androidStringResource(android.R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(androidStringResource(android.R.string.cancel))
                }
            },
        ) { DatePicker(state = dateState) }
    }
}
