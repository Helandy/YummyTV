package su.afk.yummy.tv.feature.details.ui.desktop.trailers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.feature.details.ui.desktop.trailers.view.TrailerRow
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_trailers
import su.afk.yummy.tv.feature.details.trailers.TrailersState

@Composable
fun TrailersDesktopScreen(
    state: TrailersState.State,
    effect: Flow<TrailersState.Effect>,
    onEvent: (TrailersState.Event) -> Unit,
) {
    BaseDesktopScreen(
        isLoading = state.isLoading,
        isEmpty = state.trailers.isEmpty(),
        error = if (state.error != null) stringResource(DesktopRes.string.desktop_error) else null,
        onRetry = { onEvent(TrailersState.Event.RetrySelected) },
        topBar = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onClick = { onEvent(TrailersState.Event.BackSelected) }, modifier = Modifier.testTag("detailsAuxBack")) {
                    androidx.compose.material3.Icon(DesktopIcons.Back, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(DesktopRes.string.desktop_back))
                }
                Column {
                    Text(stringResource(Res.string.details_trailers), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                }
            }
        },
    ) {
        if (state.trailers.isNotEmpty()) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.trailers) { trailer ->
                    TrailerRow(trailer) { onEvent(TrailersState.Event.TrailerSelected(trailer)) }
                }
            }
        }
    }
}
