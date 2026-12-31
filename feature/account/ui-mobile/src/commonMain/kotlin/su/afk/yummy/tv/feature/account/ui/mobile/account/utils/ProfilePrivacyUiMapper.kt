package su.afk.yummy.tv.feature.account.ui.mobile.account.utils

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.domain.account.model.ProfileListPrivacy
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_profile_social_friends
import su.afk.yummy.tv.feature.account.resources.profile_privacy_authorized
import su.afk.yummy.tv.feature.account.resources.profile_privacy_private
import su.afk.yummy.tv.feature.account.resources.profile_privacy_public
import su.afk.yummy.tv.feature.account.ui.common.android.utils.label

@Composable
internal fun ProfileListPrivacy.label() = stringResource(
    when (this) {
        ProfileListPrivacy.PUBLIC -> Res.string.profile_privacy_public
        ProfileListPrivacy.FRIENDS -> Res.string.account_profile_social_friends
        ProfileListPrivacy.AUTHORIZED -> Res.string.profile_privacy_authorized
        ProfileListPrivacy.PRIVATE -> Res.string.profile_privacy_private
    },
)
