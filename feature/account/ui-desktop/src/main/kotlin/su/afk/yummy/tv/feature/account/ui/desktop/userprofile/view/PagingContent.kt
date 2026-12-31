package su.afk.yummy.tv.feature.account.ui.desktop.userprofile.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.desktop_retry
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.user_profile_section_empty
import su.afk.yummy.tv.feature.account.resources.user_profile_section_error
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes

@Composable
internal fun PagingContent(
    loadState: LoadState,
    count: Int,
    onRetry: () -> Unit,
    content: @Composable () -> Unit,
) {
    when {
        loadState is LoadState.Loading && count == 0 -> CircularProgressIndicator()
        loadState is LoadState.Error && count == 0 -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(Res.string.user_profile_section_error), color = MaterialTheme.colorScheme.error)
            TextButton(onClick = onRetry) { Text(stringResource(DesktopRes.string.desktop_retry)) }
        }
        count == 0 -> Text(stringResource(Res.string.user_profile_section_empty))
        else -> content()
    }
}
