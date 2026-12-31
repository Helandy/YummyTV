package su.afk.yummy.tv.feature.settings.ui.desktop.librarytaborder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.model.DetailsButtonMoveDirection
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_library_tabs_order
import su.afk.yummy.tv.feature.settings.resources.settings_library_tabs_order_hint
import su.afk.yummy.tv.feature.settings.resources.settings_library_tabs_reset
import su.afk.yummy.tv.feature.settings.ui.desktop.utils.libraryTabLabel
import su.afk.yummy.tv.feature.settings.ui.desktop.view.SettingsStructureList

@Composable
fun SettingsLibraryTabOrderDesktopScreen(
    state: SettingsState.State,
    effect: Flow<SettingsState.Effect>,
    onEvent: (SettingsState.Event) -> Unit,
) {
    LaunchedEffect(Unit) { onEvent(SettingsState.Event.LibraryTabOrderScreenOpened) }
    val libraryTabs = state.libraryTabOrder
    SettingsStructureList(
        title = Res.string.settings_library_tabs_order,
        hint = Res.string.settings_library_tabs_order_hint,
        onBack = { onEvent(SettingsState.Event.BackSelected) },
    ) {
        item {
            OutlinedButton(onClick = {
                onEvent(SettingsState.Event.LibraryTabOrderReset)
            }, modifier = Modifier.testTag("resetLibraryTabOrder")) {
                Text(stringResource(Res.string.settings_library_tabs_reset))
            }
        }
        itemsIndexed(libraryTabs, key = { _, item -> item.name }) { index, tab ->
            Row(
                Modifier.fillMaxWidth().testTag("libraryTab_${tab.name}").padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("${index + 1}.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(stringResource(libraryTabLabel(tab)), Modifier.weight(1f))
                OutlinedButton(
                    onClick = { onEvent(SettingsState.Event.LibraryTabMoved(tab, DetailsButtonMoveDirection.UP)) },
                    enabled = !tab.isPinnedFirst && index > 1,
                ) { Text("↑") }
                OutlinedButton(
                    onClick = { onEvent(SettingsState.Event.LibraryTabMoved(tab, DetailsButtonMoveDirection.DOWN)) },
                    enabled = !tab.isPinnedFirst && index < libraryTabs.lastIndex,
                ) { Text("↓") }
            }
        }
    }
}
