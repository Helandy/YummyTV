package su.afk.yummy.tv.feature.settings.ui.desktop.detailssections

import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.model.DetailsButtonMoveDirection
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_details_sections_hint
import su.afk.yummy.tv.feature.settings.resources.settings_details_sections_reset
import su.afk.yummy.tv.feature.settings.resources.settings_details_sections_title
import su.afk.yummy.tv.feature.settings.ui.desktop.utils.detailsLabel
import su.afk.yummy.tv.feature.settings.ui.desktop.view.SettingsStructureList
import su.afk.yummy.tv.feature.settings.ui.desktop.view.StructureRow

@Composable
fun SettingsDetailsSectionsDesktopScreen(
    state: SettingsState.State,
    effect: Flow<SettingsState.Effect>,
    onEvent: (SettingsState.Event) -> Unit,
) {
    LaunchedEffect(Unit) { onEvent(SettingsState.Event.DetailsSectionsScreenOpened) }
    val detailsSections = state.detailsSections
    SettingsStructureList(
        title = Res.string.settings_details_sections_title,
        hint = Res.string.settings_details_sections_hint,
        onBack = { onEvent(SettingsState.Event.BackSelected) },
    ) {
        item {
            OutlinedButton(onClick = {
                onEvent(SettingsState.Event.DetailsSectionsReset)
            }, modifier = Modifier.testTag("resetDetailsSections")) {
                Text(stringResource(Res.string.settings_details_sections_reset))
            }
        }
        itemsIndexed(detailsSections, key = { _, item -> item.kind.name }) { index, item ->
            StructureRow(
                title = stringResource(detailsLabel(item.kind)),
                index = index,
                lastIndex = detailsSections.lastIndex,
                enabled = item.enabled,
                tag = "detailsSection_${item.kind.name}",
                onEnabled = {
                    onEvent(SettingsState.Event.DetailsSectionToggled(item.kind))
                },
                onMove = { delta ->
                    val direction = if (delta < 0) DetailsButtonMoveDirection.UP else DetailsButtonMoveDirection.DOWN
                    onEvent(SettingsState.Event.DetailsSectionMoved(item.kind, direction))
                },
            )
        }
    }
}
