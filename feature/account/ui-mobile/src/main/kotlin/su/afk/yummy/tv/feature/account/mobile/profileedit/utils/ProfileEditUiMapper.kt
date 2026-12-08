package su.afk.yummy.tv.feature.account.mobile.profileedit.utils

import su.afk.yummy.tv.feature.account.presentation.R
import su.afk.yummy.tv.feature.account.profileedit.ProfileEditState

internal fun ProfileEditState.MessageType.messageRes() = when (this) {
    ProfileEditState.MessageType.PROFILE_SAVED -> R.string.profile_saved
    ProfileEditState.MessageType.PROFILE_SAVE_FAILED -> R.string.profile_save_failed
    ProfileEditState.MessageType.IMAGE_SAVED -> R.string.profile_image_saved
    ProfileEditState.MessageType.IMAGE_SAVE_FAILED -> R.string.profile_image_save_failed
    ProfileEditState.MessageType.PASSWORD_CHANGED -> R.string.profile_password_changed
    ProfileEditState.MessageType.PASSWORD_CHANGE_FAILED -> R.string.profile_password_change_failed
    ProfileEditState.MessageType.PASSKEY_CREATED -> R.string.profile_passkey_created
    ProfileEditState.MessageType.PASSKEY_ALREADY_REGISTERED -> R.string.profile_passkey_already_registered
    ProfileEditState.MessageType.PASSKEY_ORIGIN_NOT_VERIFIED -> R.string.account_error_passkey_origin_not_verified
    ProfileEditState.MessageType.PASSKEY_UNAVAILABLE -> R.string.account_error_passkey_unavailable
    ProfileEditState.MessageType.PASSKEY_CREATE_FAILED -> R.string.profile_passkey_create_failed
    ProfileEditState.MessageType.ACCOUNT_UNLINKED -> R.string.profile_account_unlinked
    ProfileEditState.MessageType.ACCOUNT_UNLINK_FAILED -> R.string.profile_account_unlink_failed
}
