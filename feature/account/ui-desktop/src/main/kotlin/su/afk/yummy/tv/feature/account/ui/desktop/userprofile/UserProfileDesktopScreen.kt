package su.afk.yummy.tv.feature.account.ui.desktop.userprofile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.compose.collectAsLazyPagingItems
import coil3.compose.AsyncImage
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.user_profile_load_error
import su.afk.yummy.tv.feature.account.resources.user_profile_section_empty
import su.afk.yummy.tv.feature.account.ui.desktop.userprofile.view.CollectionRow
import su.afk.yummy.tv.feature.account.ui.desktop.userprofile.view.FriendRow
import su.afk.yummy.tv.feature.account.ui.desktop.userprofile.view.PagingContent
import su.afk.yummy.tv.feature.account.ui.desktop.userprofile.view.PostRow
import su.afk.yummy.tv.feature.account.ui.desktop.userprofile.view.ReviewRow
import su.afk.yummy.tv.feature.account.ui.desktop.userprofile.view.tabs.UserProfileDesktopTopBar
import su.afk.yummy.tv.feature.account.ui.desktop.userprofile.view.tabs.UserProfileListsTab
import su.afk.yummy.tv.feature.account.ui.desktop.userprofile.view.tabs.UserProfileOverviewTab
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
        topBar = { UserProfileDesktopTopBar(state = state, onEvent = onEvent) },
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            profile?.avatarUrl?.let {
                AsyncImage(model = it, contentDescription = null, modifier = Modifier.size(72.dp))
            }
            when (state.selectedTab) {
                UserProfileState.Tab.OVERVIEW -> UserProfileOverviewTab(state = state, onEvent = onEvent)
                UserProfileState.Tab.LISTS -> UserProfileListsTab(state = state, onEvent = onEvent)
                UserProfileState.Tab.COLLECTIONS -> PagingContent(
                    collections.loadState.refresh,
                    collections.itemCount,
                    onRetry = collections::retry,
                ) {
                    LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(collections.itemCount) { index ->
                            collections[index]?.let { collection ->
                                CollectionRow(collection) {
                                    onEvent(UserProfileState.Event.CollectionSelected(collection.id))
                                }
                            }
                        }
                    }
                }

                UserProfileState.Tab.POSTS -> PagingContent(
                    posts.loadState.refresh,
                    posts.itemCount,
                    onRetry = posts::retry,
                ) {
                    LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(posts.itemCount) { index ->
                            posts[index]?.let { post ->
                                PostRow(post) { onEvent(UserProfileState.Event.PostSelected(post.id)) }
                            }
                        }
                    }
                }

                UserProfileState.Tab.REVIEWS -> PagingContent(
                    reviews.loadState.refresh,
                    reviews.itemCount,
                    onRetry = reviews::retry,
                ) {
                    LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(reviews.itemCount) { index ->
                            reviews[index]?.let { review ->
                                ReviewRow(review) { onEvent(UserProfileState.Event.ReviewSelected(review.id)) }
                            }
                        }
                    }
                }

                UserProfileState.Tab.FRIENDS -> PagingContent(
                    friends.loadState.refresh,
                    friends.itemCount,
                    onRetry = friends::retry,
                ) {
                    LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(friends.itemCount) { index ->
                            friends[index]?.let { friend ->
                                FriendRow(friend) { onEvent(UserProfileState.Event.FriendSelected(friend.id)) }
                            }
                        }
                    }
                }
            }
        }
    }
}
