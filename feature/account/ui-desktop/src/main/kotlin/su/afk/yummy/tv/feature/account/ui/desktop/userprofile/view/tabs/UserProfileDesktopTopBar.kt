package su.afk.yummy.tv.feature.account.ui.desktop.userprofile.view.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.user_profile_friendship_error
import su.afk.yummy.tv.feature.account.resources.user_profile_login_to_friend
import su.afk.yummy.tv.feature.account.resources.user_profile_message
import su.afk.yummy.tv.feature.account.ui.desktop.userprofile.utils.friendshipLabel
import su.afk.yummy.tv.feature.account.ui.desktop.userprofile.utils.tabLabel
import su.afk.yummy.tv.feature.account.userprofile.UserProfileState
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes

@Composable
internal fun UserProfileDesktopTopBar(
    state: UserProfileState.State,
    onEvent: (UserProfileState.Event) -> Unit,
) {
    val profile = state.profile
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(
                onClick = { onEvent(UserProfileState.Event.BackSelected) },
                modifier = Modifier.testTag("userProfileBack"),
            ) {
                Text(stringResource(DesktopRes.string.desktop_back))
            }
            Text(
                profile?.nickname.orEmpty(),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
        }
        if (profile != null && !state.isOwnProfile) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    onClick = { onEvent(UserProfileState.Event.MessageSelected) },
                    modifier = Modifier.testTag("profileMessage"),
                ) {
                    Text(stringResource(Res.string.user_profile_message))
                }
                Button(
                    onClick = { onEvent(UserProfileState.Event.FriendshipActionSelected) },
                    enabled = !state.isFriendshipLoading,
                    modifier = Modifier.testTag("userProfileFriendship"),
                ) {
                    Text(stringResource(friendshipLabel(state)))
                }
                if (!state.isAuthorized) {
                    TextButton(onClick = { onEvent(UserProfileState.Event.LoginToFriendSelected) }) {
                        Text(stringResource(Res.string.user_profile_login_to_friend))
                    }
                }
                if (state.friendshipError) {
                    Text(
                        stringResource(Res.string.user_profile_friendship_error),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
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
}
