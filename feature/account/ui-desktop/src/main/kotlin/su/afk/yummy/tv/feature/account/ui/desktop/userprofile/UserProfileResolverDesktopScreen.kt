package su.afk.yummy.tv.feature.account.ui.desktop.userprofile

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.user_profile_not_found
import su.afk.yummy.tv.feature.account.userprofile.UserProfileResolverState
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes

@Composable
fun UserProfileResolverDesktopScreen(
    state: UserProfileResolverState.State,
    effect: Flow<UserProfileResolverState.Effect>,
    onEvent: (UserProfileResolverState.Event) -> Unit,
) {
    BaseDesktopScreen(
        isLoading = state.isLoading,
        isEmpty = !state.isLoading && !state.hasError,
        error = if (state.hasError) stringResource(Res.string.user_profile_not_found) else null,
        onRetry = { onEvent(UserProfileResolverState.Event.RetrySelected) },
        topBar = {
            TextButton(onClick = {
                onEvent(UserProfileResolverState.Event.BackSelected)
            }, modifier = Modifier.testTag("userProfileResolverBack")) {
                Text(stringResource(DesktopRes.string.desktop_back))
            }
        },
    ) {
        if (state.hasError) Text(stringResource(Res.string.user_profile_not_found))
    }
}
