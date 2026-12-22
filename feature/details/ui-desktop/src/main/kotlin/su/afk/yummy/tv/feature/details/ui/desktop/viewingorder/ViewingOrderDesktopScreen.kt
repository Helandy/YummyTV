package su.afk.yummy.tv.feature.details.ui.desktop.viewingorder

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.*
import su.afk.yummy.tv.feature.details.viewingorder.ViewingOrderState

@Composable
fun ViewingOrderDesktopScreen(
    state: ViewingOrderState.State,
    effect: Flow<ViewingOrderState.Effect>,
    onEvent: (ViewingOrderState.Event) -> Unit,
) {
    BaseDesktopScreen(topBar = {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { onEvent(ViewingOrderState.Event.BackSelected) }, modifier = Modifier.testTag("viewingOrderBack")) {
                Text(stringResource(Res.string.desktop_back))
            }
            Text(stringResource(Res.string.desktop_viewing_order), style = MaterialTheme.typography.headlineSmall)
        }
    }) {
        when {
            state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            state.error != null -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(Res.string.desktop_error))
                Button(onClick = { onEvent(ViewingOrderState.Event.RetrySelected) }, modifier = Modifier.testTag("viewingOrderRetry")) {
                    Text(stringResource(Res.string.desktop_retry))
                }
            }
            state.items.isEmpty() -> Text(stringResource(Res.string.desktop_viewing_order_empty))
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().testTag("viewingOrderList"),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(state.items, key = { index, item -> "${item.animeId}:$index" }) { index, item ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable { onEvent(ViewingOrderState.Event.AnimeSelected(item.animeId)) }
                            .testTag("viewingOrder_$index"),
                        shape = MaterialTheme.shapes.medium,
                        color = if (item.animeId == state.currentAnimeId) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${index + 1}. ${item.title}", style = MaterialTheme.typography.titleMedium)
                            val metadata = listOfNotNull(item.relation?.takeIf { it.isNotBlank() }, item.type?.takeIf { it.isNotBlank() }, item.year?.toString())
                            if (metadata.isNotEmpty()) Text(metadata.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                            if (item.animeId == state.currentAnimeId) Text(stringResource(Res.string.desktop_viewing_order_current), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}
