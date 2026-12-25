package su.afk.yummy.tv.feature.account.ui.desktop.userprofile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.paging.compose.collectAsLazyPagingItems
import coil3.compose.AsyncImage
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_retry
import su.afk.yummy.tv.feature.account.ui.desktop.userprofile.utils.friendshipLabel
import su.afk.yummy.tv.feature.account.ui.desktop.userprofile.utils.listFilterLabel
import su.afk.yummy.tv.feature.account.ui.desktop.userprofile.utils.tabLabel
import su.afk.yummy.tv.feature.account.ui.desktop.userprofile.view.AnimeListRow
import su.afk.yummy.tv.feature.account.ui.desktop.userprofile.view.CollectionRow
import su.afk.yummy.tv.feature.account.ui.desktop.userprofile.view.FriendRow
import su.afk.yummy.tv.feature.account.ui.desktop.userprofile.view.PagingContent
import su.afk.yummy.tv.feature.account.ui.desktop.userprofile.view.PostRow
import su.afk.yummy.tv.feature.account.ui.desktop.userprofile.view.ReviewRow
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.user_profile_comments_all
import su.afk.yummy.tv.feature.account.resources.user_profile_comments_empty
import su.afk.yummy.tv.feature.account.resources.user_profile_comments_error
import su.afk.yummy.tv.feature.account.resources.user_profile_days_online
import su.afk.yummy.tv.feature.account.resources.user_profile_friendship_error
import su.afk.yummy.tv.feature.account.resources.user_profile_list_counts
import su.afk.yummy.tv.feature.account.resources.user_profile_lists_hidden
import su.afk.yummy.tv.feature.account.resources.user_profile_load_error
import su.afk.yummy.tv.feature.account.resources.user_profile_login_to_friend
import su.afk.yummy.tv.feature.account.resources.user_profile_message
import su.afk.yummy.tv.feature.account.resources.user_profile_section_empty
import su.afk.yummy.tv.feature.account.resources.user_profile_section_error
import su.afk.yummy.tv.feature.account.resources.user_profile_social_counts
import su.afk.yummy.tv.feature.account.resources.user_profile_tab_friends
import su.afk.yummy.tv.feature.account.userprofile.UserProfileState

@Composable
fun UserProfileDesktopScreen(
    state: UserProfileState.State,
    effect: Flow<UserProfileState.Effect>,
    onEvent: (UserProfileState.Event) -> Unit,
) {
    val collections = state.collections.collectAsLazyPagingItems()
    val posts = state.posts.collectAsLazyPagingItems()
    val reviews = state.reviews.collectAsLazyPagingItems()
    val friends = state.friends.collectAsLazyPagingItems()
    val profile = state.profile

    BaseDesktopScreen(
        isLoading = state.isOverviewLoading && profile == null,
        isEmpty = !state.isOverviewLoading && profile == null && !state.overviewError,
        error = if (state.overviewError) stringResource(Res.string.user_profile_load_error) else null,
        onRetry = { onEvent(UserProfileState.Event.RetryOverviewSelected) },
        emptyContent = { Text(stringResource(Res.string.user_profile_section_empty)) },
        topBar = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { onEvent(UserProfileState.Event.BackSelected) }, modifier = Modifier.testTag("userProfileBack")) {
                        Text(stringResource(DesktopRes.string.desktop_back))
                    }
                    Text(profile?.nickname.orEmpty(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                }
                if (profile != null && !state.isOwnProfile) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { onEvent(UserProfileState.Event.MessageSelected) }, modifier = Modifier.testTag("profileMessage")) {
                            Text(stringResource(Res.string.user_profile_message))
                        }
                        Button(onClick = { onEvent(UserProfileState.Event.FriendshipActionSelected) }, enabled = !state.isFriendshipLoading, modifier = Modifier.testTag("userProfileFriendship")) {
                            Text(stringResource(friendshipLabel(state)))
                        }
                        if (!state.isAuthorized) TextButton(onClick = { onEvent(UserProfileState.Event.LoginToFriendSelected) }) {
                            Text(stringResource(Res.string.user_profile_login_to_friend))
                        }
                        if (state.friendshipError) Text(stringResource(Res.string.user_profile_friendship_error), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            if (state.visibleTabs.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.visibleTabs.forEach { tab ->
                        FilterChip(
                            selected = state.selectedTab == tab,
                            onClick = { onEvent(UserProfileState.Event.TabSelected(tab)) },
                            label = { Text(stringResource(tabLabel(tab))) },
                            modifier = Modifier.testTag("userProfileTab_${tab.name.lowercase()}"),
                        )
                    }
                }
            }
        },
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            profile?.avatarUrl?.let { AsyncImage(model = it, contentDescription = null, modifier = Modifier.size(72.dp)) }
            when (state.selectedTab) {
                UserProfileState.Tab.OVERVIEW -> {
                    profile?.about?.takeIf { it.isNotBlank() }?.let { Text(it) }
                    profile?.let {
                        Text("id${it.userId} · ${stringResource(Res.string.user_profile_days_online, it.daysOnline)}", style = MaterialTheme.typography.bodySmall)
                        Text(stringResource(Res.string.user_profile_list_counts, it.counts.watching, it.counts.planned, it.counts.completed), style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(Res.string.user_profile_social_counts, it.socialCounts.friends, it.socialCounts.collections), style = MaterialTheme.typography.bodyMedium)
                        TextButton(onClick = { onEvent(UserProfileState.Event.FriendsSelected(it.userId)) }, modifier = Modifier.testTag("userProfileAllFriends")) {
                            Text(stringResource(Res.string.user_profile_tab_friends))
                        }
                    }
                    if (state.comments.isLoading && state.comments.items.isEmpty()) CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    if (state.comments.error) {
                        Text(stringResource(Res.string.user_profile_comments_error), color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = { onEvent(UserProfileState.Event.RetryCommentsSelected) }) { Text(stringResource(DesktopRes.string.desktop_retry)) }
                    }
                    if (state.comments.loaded && state.comments.items.isEmpty() && !state.comments.error) Text(stringResource(Res.string.user_profile_comments_empty))
                    state.comments.items.forEach { comment ->
                        Text(
                            comment.text,
                            modifier = Modifier.fillMaxWidth().clickable { comment.animeId?.let { onEvent(UserProfileState.Event.CommentAnimeSelected(it)) } }.padding(8.dp),
                            maxLines = 3,
                        )
                    }
                    TextButton(onClick = { onEvent(UserProfileState.Event.CommentsSelected) }, modifier = Modifier.testTag("userProfileComments")) {
                        Text(stringResource(Res.string.user_profile_comments_all))
                    }
                }
                UserProfileState.Tab.LISTS -> {
                    if (!state.listsHidden) Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        UserProfileState.ListFilter.entries.forEach { filter ->
                            FilterChip(
                                selected = state.selectedList == filter,
                                onClick = { onEvent(UserProfileState.Event.ListFilterSelected(filter)) },
                                label = { Text(stringResource(listFilterLabel(filter))) },
                            )
                        }
                    }
                    if (state.listsHidden) Text(stringResource(Res.string.user_profile_lists_hidden))
                    else if (state.lists.isLoading && state.lists.items.isEmpty()) CircularProgressIndicator()
                    else if (state.lists.error) Text(stringResource(Res.string.user_profile_section_error), color = MaterialTheme.colorScheme.error)
                    else if (state.lists.items.isEmpty()) Text(stringResource(Res.string.user_profile_section_empty))
                    else LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(state.lists.items, key = { it.animeId }) { item -> AnimeListRow(item) { onEvent(UserProfileState.Event.AnimeSelected(item.animeId, item.title)) } }
                    }
                }
                UserProfileState.Tab.COLLECTIONS -> PagingContent(collections.loadState.refresh, collections.itemCount, onRetry = collections::retry) {
                    LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(collections.itemCount) { index -> collections[index]?.let { collection -> CollectionRow(collection) { onEvent(UserProfileState.Event.CollectionSelected(collection.id)) } } }
                    }
                }
                UserProfileState.Tab.POSTS -> PagingContent(posts.loadState.refresh, posts.itemCount, onRetry = posts::retry) {
                    LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(posts.itemCount) { index -> posts[index]?.let { post -> PostRow(post) { onEvent(UserProfileState.Event.PostSelected(post.id)) } } }
                    }
                }
                UserProfileState.Tab.REVIEWS -> PagingContent(reviews.loadState.refresh, reviews.itemCount, onRetry = reviews::retry) {
                    LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(reviews.itemCount) { index -> reviews[index]?.let { review -> ReviewRow(review) { onEvent(UserProfileState.Event.ReviewSelected(review.id)) } } }
                    }
                }
                UserProfileState.Tab.FRIENDS -> PagingContent(friends.loadState.refresh, friends.itemCount, onRetry = friends::retry) {
                    LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(friends.itemCount) { index -> friends[index]?.let { friend -> FriendRow(friend) { onEvent(UserProfileState.Event.FriendSelected(friend.id)) } } }
                    }
                }
            }
            if (state.selectedTab == UserProfileState.Tab.LISTS && state.lists.isLoading) CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            if (state.selectedTab == UserProfileState.Tab.LISTS && state.lists.error) TextButton(onClick = { onEvent(UserProfileState.Event.RetryTabSelected) }) { Text(stringResource(DesktopRes.string.desktop_retry)) }
        }
    }
}
