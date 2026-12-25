package su.afk.yummy.tv.feature.account.ui.mobile.profileedit.utils

import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_error_passkey_origin_not_verified
import su.afk.yummy.tv.feature.account.resources.account_error_passkey_unavailable
import su.afk.yummy.tv.feature.account.resources.profile_account_unlink_failed
import su.afk.yummy.tv.feature.account.resources.profile_account_unlinked
import su.afk.yummy.tv.feature.account.resources.profile_image_save_failed
import su.afk.yummy.tv.feature.account.resources.profile_image_saved
import su.afk.yummy.tv.feature.account.resources.profile_passkey_already_registered
import su.afk.yummy.tv.feature.account.resources.profile_passkey_create_failed
import su.afk.yummy.tv.feature.account.resources.profile_passkey_created
import su.afk.yummy.tv.feature.account.resources.profile_password_change_failed
import su.afk.yummy.tv.feature.account.resources.profile_password_changed
import su.afk.yummy.tv.feature.account.resources.profile_save_failed
import su.afk.yummy.tv.feature.account.resources.profile_saved
import su.afk.yummy.tv.feature.account.profileedit.ProfileEditState

internal fun ProfileEditState.MessageType.messageRes() = when (this) {
    ProfileEditState.MessageType.PROFILE_SAVED -> Res.string.profile_saved
    ProfileEditState.MessageType.PROFILE_SAVE_FAILED -> Res.string.profile_save_failed
    ProfileEditState.MessageType.IMAGE_SAVED -> Res.string.profile_image_saved
    ProfileEditState.MessageType.IMAGE_SAVE_FAILED -> Res.string.profile_image_save_failed
    ProfileEditState.MessageType.PASSWORD_CHANGED -> Res.string.profile_password_changed
    ProfileEditState.MessageType.PASSWORD_CHANGE_FAILED -> Res.string.profile_password_change_failed
    ProfileEditState.MessageType.PASSKEY_CREATED -> Res.string.profile_passkey_created
    ProfileEditState.MessageType.PASSKEY_ALREADY_REGISTERED -> Res.string.profile_passkey_already_registered
    ProfileEditState.MessageType.PASSKEY_ORIGIN_NOT_VERIFIED -> Res.string.account_error_passkey_origin_not_verified
    ProfileEditState.MessageType.PASSKEY_UNAVAILABLE -> Res.string.account_error_passkey_unavailable
    ProfileEditState.MessageType.PASSKEY_CREATE_FAILED -> Res.string.profile_passkey_create_failed
    ProfileEditState.MessageType.ACCOUNT_UNLINKED -> Res.string.profile_account_unlinked
    ProfileEditState.MessageType.ACCOUNT_UNLINK_FAILED -> Res.string.profile_account_unlink_failed
}
