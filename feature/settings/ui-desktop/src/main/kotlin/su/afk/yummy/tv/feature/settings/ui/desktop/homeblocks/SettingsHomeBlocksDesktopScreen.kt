package su.afk.yummy.tv.feature.settings.ui.desktop.homeblocks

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
import su.afk.yummy.tv.feature.settings.resources.settings_home_block_hidden
import su.afk.yummy.tv.feature.settings.resources.settings_home_block_shown
import su.afk.yummy.tv.feature.settings.resources.settings_home_blocks_hint
import su.afk.yummy.tv.feature.settings.resources.settings_home_blocks_reset
import su.afk.yummy.tv.feature.settings.resources.settings_home_blocks_title
import su.afk.yummy.tv.feature.settings.ui.desktop.utils.homeBlockLabel
import su.afk.yummy.tv.feature.settings.ui.desktop.view.SettingsStructureList
import su.afk.yummy.tv.feature.settings.ui.desktop.view.StructureRow

@Composable
fun SettingsHomeBlocksDesktopScreen(
    state: SettingsState.State,
    effect: Flow<SettingsState.Effect>,
    onEvent: (SettingsState.Event) -> Unit,
) {
    LaunchedEffect(Unit) { onEvent(SettingsState.Event.HomeBlocksScreenOpened) }
    val homeBlocks = state.homeBlocks
    SettingsStructureList(
        title = Res.string.settings_home_blocks_title,
        hint = Res.string.settings_home_blocks_hint,
        onBack = { onEvent(SettingsState.Event.BackSelected) },
    ) {
        item {
            OutlinedButton(onClick = {
                onEvent(SettingsState.Event.HomeBlocksReset)
            }, modifier = Modifier.testTag("resetHomeBlocks")) {
                Text(stringResource(Res.string.settings_home_blocks_reset))
            }
        }
        itemsIndexed(homeBlocks, key = { _, item -> item.kind.name }) { index, item ->
            StructureRow(
                title = stringResource(homeBlockLabel(item.kind)),
                index = index,
                lastIndex = homeBlocks.lastIndex,
                enabled = item.enabled,
                tag = "homeBlock_${item.kind.name}",
                onEnabled = {
                    onEvent(SettingsState.Event.HomeBlockToggled(item.kind))
                },
                onMove = { delta ->
                    val direction = if (delta < 0) DetailsButtonMoveDirection.UP else DetailsButtonMoveDirection.DOWN
                    onEvent(SettingsState.Event.HomeBlockMoved(item.kind, direction))
                },
                status = stringResource(
                    if (item.enabled) Res.string.settings_home_block_shown else Res.string.settings_home_block_hidden,
                ),
            )
        }
    }
}
