package su.afk.yummy.tv.feature.account.ui.desktop.profileedit.utils

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.tv.domain.account.model.LinkedAccountProvider
import su.afk.yummy.tv.domain.account.model.ProfileListPrivacy
import su.afk.yummy.tv.domain.account.model.UserProfileSex
import su.afk.yummy.tv.feature.account.profileedit.ProfileEditState
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_profile_sex_female
import su.afk.yummy.tv.feature.account.resources.account_profile_sex_male
import su.afk.yummy.tv.feature.account.resources.account_profile_sex_unknown
import su.afk.yummy.tv.feature.account.resources.profile_account_unlink_failed
import su.afk.yummy.tv.feature.account.resources.profile_account_unlinked
import su.afk.yummy.tv.feature.account.resources.profile_image_save_failed
import su.afk.yummy.tv.feature.account.resources.profile_image_saved
import su.afk.yummy.tv.feature.account.resources.profile_linked_discord
import su.afk.yummy.tv.feature.account.resources.profile_linked_shikimori
import su.afk.yummy.tv.feature.account.resources.profile_linked_telegram
import su.afk.yummy.tv.feature.account.resources.profile_linked_vk
import su.afk.yummy.tv.feature.account.resources.profile_passkey_already_registered
import su.afk.yummy.tv.feature.account.resources.profile_passkey_create_failed
import su.afk.yummy.tv.feature.account.resources.profile_passkey_created
import su.afk.yummy.tv.feature.account.resources.profile_passkey_origin_not_verified
import su.afk.yummy.tv.feature.account.resources.profile_passkey_unavailable
import su.afk.yummy.tv.feature.account.resources.profile_password_change_failed
import su.afk.yummy.tv.feature.account.resources.profile_password_changed
import su.afk.yummy.tv.feature.account.resources.profile_privacy_authorized
import su.afk.yummy.tv.feature.account.resources.profile_privacy_friends
import su.afk.yummy.tv.feature.account.resources.profile_privacy_private
import su.afk.yummy.tv.feature.account.resources.profile_privacy_public
import su.afk.yummy.tv.feature.account.resources.profile_save_failed
import su.afk.yummy.tv.feature.account.resources.profile_saved

internal fun providerLabel(value: LinkedAccountProvider): StringResource = when (value) {
    LinkedAccountProvider.VK -> Res.string.profile_linked_vk
    LinkedAccountProvider.TELEGRAM -> Res.string.profile_linked_telegram
    LinkedAccountProvider.DISCORD -> Res.string.profile_linked_discord
    LinkedAccountProvider.SHIKIMORI -> Res.string.profile_linked_shikimori
}

internal fun privacyLabel(value: ProfileListPrivacy): StringResource = when (value) {
    ProfileListPrivacy.PUBLIC -> Res.string.profile_privacy_public
    ProfileListPrivacy.FRIENDS -> Res.string.profile_privacy_friends
    ProfileListPrivacy.AUTHORIZED -> Res.string.profile_privacy_authorized
    ProfileListPrivacy.PRIVATE -> Res.string.profile_privacy_private
}

internal fun sexLabel(value: UserProfileSex): StringResource = when (value) {
    UserProfileSex.UNKNOWN -> Res.string.account_profile_sex_unknown
    UserProfileSex.MALE -> Res.string.account_profile_sex_male
    UserProfileSex.FEMALE -> Res.string.account_profile_sex_female
}

internal fun messageResource(type: ProfileEditState.MessageType): StringResource = when (type) {
    ProfileEditState.MessageType.PROFILE_SAVED -> Res.string.profile_saved
    ProfileEditState.MessageType.PROFILE_SAVE_FAILED -> Res.string.profile_save_failed
    ProfileEditState.MessageType.IMAGE_SAVED -> Res.string.profile_image_saved
    ProfileEditState.MessageType.IMAGE_SAVE_FAILED -> Res.string.profile_image_save_failed
    ProfileEditState.MessageType.PASSWORD_CHANGED -> Res.string.profile_password_changed
    ProfileEditState.MessageType.PASSWORD_CHANGE_FAILED -> Res.string.profile_password_change_failed
    ProfileEditState.MessageType.PASSKEY_CREATED -> Res.string.profile_passkey_created
    ProfileEditState.MessageType.PASSKEY_ALREADY_REGISTERED -> Res.string.profile_passkey_already_registered
    ProfileEditState.MessageType.PASSKEY_ORIGIN_NOT_VERIFIED -> Res.string.profile_passkey_origin_not_verified
    ProfileEditState.MessageType.PASSKEY_UNAVAILABLE -> Res.string.profile_passkey_unavailable
    ProfileEditState.MessageType.PASSKEY_CREATE_FAILED -> Res.string.profile_passkey_create_failed
    ProfileEditState.MessageType.ACCOUNT_UNLINKED -> Res.string.profile_account_unlinked
    ProfileEditState.MessageType.ACCOUNT_UNLINK_FAILED -> Res.string.profile_account_unlink_failed
}
