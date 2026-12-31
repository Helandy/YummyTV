package su.afk.yummy.tv.feature.account.ui.mobile.userprofile.utils

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.domain.account.model.FriendshipStatus
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_profile_social_collections
import su.afk.yummy.tv.feature.account.resources.account_profile_social_friends
import su.afk.yummy.tv.feature.account.resources.account_profile_social_reviews
import su.afk.yummy.tv.feature.account.resources.user_profile_accept_friend
import su.afk.yummy.tv.feature.account.resources.user_profile_add_friend
import su.afk.yummy.tv.feature.account.resources.user_profile_cancel_friend_request
import su.afk.yummy.tv.feature.account.resources.user_profile_remove_friend
import su.afk.yummy.tv.feature.account.resources.user_profile_tab_lists
import su.afk.yummy.tv.feature.account.resources.user_profile_tab_overview
import su.afk.yummy.tv.feature.account.resources.user_profile_tab_posts
import su.afk.yummy.tv.feature.account.ui.common.android.utils.label
import su.afk.yummy.tv.feature.account.userprofile.UserProfileState

@Composable
internal fun FriendshipStatus.friendshipActionLabel(): String = stringResource(
    when (this) {
        FriendshipStatus.NONE -> Res.string.user_profile_add_friend
        FriendshipStatus.FOLLOWERS,
        FriendshipStatus.REQUESTS,
        -> Res.string.user_profile_accept_friend

        FriendshipStatus.FOLLOWING,
        FriendshipStatus.SENT_REQUESTS,
        -> Res.string.user_profile_cancel_friend_request

        FriendshipStatus.FRIENDS -> Res.string.user_profile_remove_friend
    },
)

@Composable
internal fun UserProfileState.Tab.label(): String = when (this) {
    UserProfileState.Tab.OVERVIEW -> stringResource(Res.string.user_profile_tab_overview)
    UserProfileState.Tab.LISTS -> stringResource(Res.string.user_profile_tab_lists)
    UserProfileState.Tab.COLLECTIONS -> stringResource(Res.string.account_profile_social_collections)
    UserProfileState.Tab.POSTS -> stringResource(Res.string.user_profile_tab_posts)
    UserProfileState.Tab.REVIEWS -> stringResource(Res.string.account_profile_social_reviews)
    UserProfileState.Tab.FRIENDS -> stringResource(Res.string.account_profile_social_friends)
}
