package su.afk.yummy.tv.feature.details.ui.desktop.sitelink

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_site_link_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_site_link_title
import su.afk.yummy.tv.feature.details.sitelink.DetailsSiteLinkState

@Composable
fun DetailsSiteLinkDesktopScreen(
    state: DetailsSiteLinkState.State,
    effect: Flow<DetailsSiteLinkState.Effect>,
    onEvent: (DetailsSiteLinkState.Event) -> Unit,
) {
    BaseDesktopScreen(
        isLoading = !state.isFailed,
        error = if (state.isFailed) stringResource(Res.string.desktop_site_link_error) else null,
        onRetry = { onEvent(DetailsSiteLinkState.Event.RetrySelected) },
        retryTag = "siteLinkRetry",
        topBar = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onClick = {
                    onEvent(DetailsSiteLinkState.Event.BackSelected)
                }, modifier = Modifier.testTag("siteLinkBack")) { Text(stringResource(Res.string.desktop_back)) }
                Text(stringResource(Res.string.desktop_site_link_title), style = MaterialTheme.typography.headlineSmall)
            }
        },
    ) {}
}
