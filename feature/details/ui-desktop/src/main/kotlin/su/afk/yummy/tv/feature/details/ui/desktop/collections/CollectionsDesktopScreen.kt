package su.afk.yummy.tv.feature.details.ui.desktop.collections

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import su.afk.yummy.tv.core.designsystem.desktop.desktop_aux_views
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.feature.details.collections.CollectionsState
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_collections_button

@Composable
fun CollectionsDesktopScreen(
    state: CollectionsState.State,
    effect: Flow<CollectionsState.Effect>,
    onEvent: (CollectionsState.Event) -> Unit,
) {
    BaseDesktopScreen(
        isLoading = state.isLoading,
        isEmpty = state.collections.isEmpty(),
        error = if (state.error != null) stringResource(DesktopRes.string.desktop_error) else null,
        onRetry = { onEvent(CollectionsState.Event.RetrySelected) },
        topBar = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onClick = { onEvent(CollectionsState.Event.BackSelected) }, modifier = Modifier.testTag("detailsAuxBack")) {
                    androidx.compose.material3.Icon(DesktopIcons.Back, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(DesktopRes.string.desktop_back))
                }
                Column {
                    Text(stringResource(Res.string.details_collections_button), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                }
            }
        },
    ) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(state.collections) { collection ->
                Column(
                    Modifier.fillMaxWidth().clickable { onEvent(CollectionsState.Event.CollectionSelected(collection.id)) }
                        .testTag("collection_${collection.id}").padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(collection.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                    collection.description.takeIf { it.isNotBlank() }?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    collection.views?.let { Text("${stringResource(DesktopRes.string.desktop_aux_views)}: $it", style = MaterialTheme.typography.labelSmall) }
                }
            }
        }
    }
}
