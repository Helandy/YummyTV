package su.afk.yummy.tv.feature.account.ui.desktop.userprofile.utils

import androidx.compose.runtime.getValue
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_profile_list_completed
import su.afk.yummy.tv.feature.account.resources.account_profile_list_dropped
import su.afk.yummy.tv.feature.account.resources.account_profile_list_favorite
import su.afk.yummy.tv.feature.account.resources.account_profile_list_planned
import su.afk.yummy.tv.feature.account.resources.account_profile_list_postponed
import su.afk.yummy.tv.feature.account.resources.account_profile_list_watching
import su.afk.yummy.tv.feature.account.resources.user_profile_accept_friend
import su.afk.yummy.tv.feature.account.resources.user_profile_add_friend
import su.afk.yummy.tv.feature.account.resources.user_profile_cancel_friend_request
import su.afk.yummy.tv.feature.account.resources.user_profile_remove_friend
import su.afk.yummy.tv.feature.account.resources.user_profile_tab_collections
import su.afk.yummy.tv.feature.account.resources.user_profile_tab_friends
import su.afk.yummy.tv.feature.account.resources.user_profile_tab_lists
import su.afk.yummy.tv.feature.account.resources.user_profile_tab_overview
import su.afk.yummy.tv.feature.account.resources.user_profile_tab_posts
import su.afk.yummy.tv.feature.account.resources.user_profile_tab_reviews
import su.afk.yummy.tv.feature.account.userprofile.UserProfileState

internal fun tabLabel(tab: UserProfileState.Tab) = when (tab) {
    UserProfileState.Tab.OVERVIEW -> Res.string.user_profile_tab_overview
    UserProfileState.Tab.LISTS -> Res.string.user_profile_tab_lists
    UserProfileState.Tab.COLLECTIONS -> Res.string.user_profile_tab_collections
    UserProfileState.Tab.POSTS -> Res.string.user_profile_tab_posts
    UserProfileState.Tab.REVIEWS -> Res.string.user_profile_tab_reviews
    UserProfileState.Tab.FRIENDS -> Res.string.user_profile_tab_friends
}

internal fun friendshipLabel(state: UserProfileState.State) = when (state.friendshipStatus.name) {
    "REQUESTS" -> Res.string.user_profile_accept_friend
    "SENT_REQUESTS" -> Res.string.user_profile_cancel_friend_request
    "FRIENDS" -> Res.string.user_profile_remove_friend
    else -> Res.string.user_profile_add_friend
}

internal fun listFilterLabel(filter: UserProfileState.ListFilter) = when (filter) {
    UserProfileState.ListFilter.WATCHING -> Res.string.account_profile_list_watching
    UserProfileState.ListFilter.PLANNED -> Res.string.account_profile_list_planned
    UserProfileState.ListFilter.COMPLETED -> Res.string.account_profile_list_completed
    UserProfileState.ListFilter.POSTPONED -> Res.string.account_profile_list_postponed
    UserProfileState.ListFilter.DROPPED -> Res.string.account_profile_list_dropped
    UserProfileState.ListFilter.FAVORITES -> Res.string.account_profile_list_favorite
}
