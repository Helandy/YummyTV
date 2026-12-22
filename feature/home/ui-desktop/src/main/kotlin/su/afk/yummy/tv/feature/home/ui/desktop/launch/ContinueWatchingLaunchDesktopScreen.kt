package su.afk.yummy.tv.feature.home.ui.desktop.launch

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.flow.Flow
import su.afk.yummy.tv.feature.home.launch.ContinueWatchingLaunchState

@Composable
fun ContinueWatchingLaunchDesktopScreen(
    state: ContinueWatchingLaunchState.State,
    effect: Flow<ContinueWatchingLaunchState.Effect>,
    onEvent: (ContinueWatchingLaunchState.Event) -> Unit,
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(modifier = Modifier.testTag("continueLaunch"))
    }
}
