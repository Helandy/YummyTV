package su.afk.yummy.tv.feature.account.ui.desktop.userprofile.view.tabs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.desktop_retry
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.user_profile_comments_all
import su.afk.yummy.tv.feature.account.resources.user_profile_comments_empty
import su.afk.yummy.tv.feature.account.resources.user_profile_comments_error
import su.afk.yummy.tv.feature.account.resources.user_profile_days_online
import su.afk.yummy.tv.feature.account.resources.user_profile_list_counts
import su.afk.yummy.tv.feature.account.resources.user_profile_lists_hidden
import su.afk.yummy.tv.feature.account.resources.user_profile_section_empty
import su.afk.yummy.tv.feature.account.resources.user_profile_section_error
import su.afk.yummy.tv.feature.account.resources.user_profile_social_counts
import su.afk.yummy.tv.feature.account.resources.user_profile_tab_friends
import su.afk.yummy.tv.feature.account.ui.desktop.userprofile.utils.listFilterLabel
import su.afk.yummy.tv.feature.account.ui.desktop.userprofile.view.AnimeListRow
import su.afk.yummy.tv.feature.account.userprofile.UserProfileState
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes

@Composable
internal fun UserProfileOverviewTab(
    state: UserProfileState.State,
    onEvent: (UserProfileState.Event) -> Unit,
) {
    val profile = state.profile
    profile?.about?.takeIf { it.isNotBlank() }?.let { Text(it) }
    profile?.let {
        Text(
            "id${it.userId} · ${stringResource(Res.string.user_profile_days_online, it.daysOnline)}",
            style = MaterialTheme.typography.bodySmall,
        )
        Text(
            stringResource(
                Res.string.user_profile_list_counts,
                it.counts.watching,
                it.counts.planned,
                it.counts.completed,
            ),
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            stringResource(
                Res.string.user_profile_social_counts,
                it.socialCounts.friends,
                it.socialCounts.collections,
            ),
            style = MaterialTheme.typography.bodyMedium,
        )
        TextButton(
            onClick = { onEvent(UserProfileState.Event.FriendsSelected(it.userId)) },
            modifier = Modifier.testTag("userProfileAllFriends"),
        ) {
            Text(stringResource(Res.string.user_profile_tab_friends))
        }
    }
    if (state.comments.isLoading && state.comments.items.isEmpty()) {
        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
    }
    if (state.comments.error) {
        Text(
            stringResource(Res.string.user_profile_comments_error),
            color = MaterialTheme.colorScheme.error,
        )
        TextButton(onClick = { onEvent(UserProfileState.Event.RetryCommentsSelected) }) {
            Text(stringResource(DesktopRes.string.desktop_retry))
        }
    }
    if (state.comments.loaded && state.comments.items.isEmpty() && !state.comments.error) {
        Text(stringResource(Res.string.user_profile_comments_empty))
    }
    state.comments.items.forEach { comment ->
        Text(
            comment.text,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { comment.animeId?.let { onEvent(UserProfileState.Event.CommentAnimeSelected(it)) } }
                .padding(8.dp),
            maxLines = 3,
        )
    }
    TextButton(
        onClick = { onEvent(UserProfileState.Event.CommentsSelected) },
        modifier = Modifier.testTag("userProfileComments"),
    ) {
        Text(stringResource(Res.string.user_profile_comments_all))
    }
}

@Composable
internal fun ColumnScope.UserProfileListsTab(
    state: UserProfileState.State,
    onEvent: (UserProfileState.Event) -> Unit,
) {
    if (!state.listsHidden) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            UserProfileState.ListFilter.entries.forEach { filter ->
                FilterChip(
                    selected = state.selectedList == filter,
                    onClick = { onEvent(UserProfileState.Event.ListFilterSelected(filter)) },
                    label = { Text(stringResource(listFilterLabel(filter))) },
                )
            }
        }
    }
    when {
        state.listsHidden -> Text(stringResource(Res.string.user_profile_lists_hidden))
        state.lists.isLoading && state.lists.items.isEmpty() -> CircularProgressIndicator()
        state.lists.error -> Text(
            stringResource(Res.string.user_profile_section_error),
            color = MaterialTheme.colorScheme.error,
        )

        state.lists.items.isEmpty() -> Text(stringResource(Res.string.user_profile_section_empty))
        else -> LazyColumn(
            Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(state.lists.items, key = { it.animeId }) { item ->
                AnimeListRow(item) {
                    onEvent(UserProfileState.Event.AnimeSelected(item.animeId, item.title))
                }
            }
        }
    }
    if (state.lists.isLoading) {
        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
    }
    if (state.lists.error) {
        TextButton(onClick = { onEvent(UserProfileState.Event.RetryTabSelected) }) {
            Text(stringResource(DesktopRes.string.desktop_retry))
        }
    }
}
