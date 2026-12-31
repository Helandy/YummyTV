package su.afk.yummy.tv.feature.account.ui.mobile.userprofile

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseScreen
import su.afk.yummy.tv.core.designsystem.components.YummyLoadingIndicator
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileTopBar
import su.afk.yummy.tv.core.designsystem.mobile.state.MobileMessage
import su.afk.yummy.tv.core.designsystem.ui.resources.common_retry
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_tab_profile
import su.afk.yummy.tv.feature.account.resources.user_profile_not_found
import su.afk.yummy.tv.feature.account.userprofile.UserProfileResolverState
import su.afk.yummy.tv.core.designsystem.ui.resources.Res as CoreRes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserProfileResolverMobileScreen(
    state: UserProfileResolverState.State,
    effect: Flow<UserProfileResolverState.Effect>,
    onEvent: (UserProfileResolverState.Event) -> Unit,
) {
    BaseScreen(
        isScroll = false,
        customTopBar = {
            MobileTopBar(
                title = stringResource(Res.string.account_tab_profile),
                onBack = { onEvent(UserProfileResolverState.Event.BackSelected) },
            )
        },
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (state.isLoading) {
                YummyLoadingIndicator()
            } else {
                MobileMessage(
                    title = stringResource(Res.string.user_profile_not_found),
                    icon = Icons.Default.PersonOff,
                    actionLabel = stringResource(CoreRes.string.common_retry),
                    onAction = { onEvent(UserProfileResolverState.Event.RetrySelected) },
                )
            }
        }
    }
}
