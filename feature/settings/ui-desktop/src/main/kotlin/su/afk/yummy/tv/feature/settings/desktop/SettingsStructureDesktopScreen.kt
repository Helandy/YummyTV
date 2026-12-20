package su.afk.yummy.tv.feature.settings.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.model.settings.DetailsSectionKind
import su.afk.yummy.tv.core.model.settings.HomeBlockKind
import su.afk.yummy.tv.core.model.settings.LibraryTabKind
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.model.DetailsButtonMoveDirection
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_details_section_collections
import su.afk.yummy.tv.feature.settings.resources.settings_details_section_comments
import su.afk.yummy.tv.feature.settings.resources.settings_details_section_description
import su.afk.yummy.tv.feature.settings.resources.settings_details_section_info
import su.afk.yummy.tv.feature.settings.resources.settings_details_section_rating
import su.afk.yummy.tv.feature.settings.resources.settings_details_section_reviews
import su.afk.yummy.tv.feature.settings.resources.settings_details_section_screenshots
import su.afk.yummy.tv.feature.settings.resources.settings_details_section_similar
import su.afk.yummy.tv.feature.settings.resources.settings_details_section_universe
import su.afk.yummy.tv.feature.settings.resources.settings_details_section_video
import su.afk.yummy.tv.feature.settings.resources.settings_details_sections_hint
import su.afk.yummy.tv.feature.settings.resources.settings_details_sections_reset
import su.afk.yummy.tv.feature.settings.resources.settings_details_sections_title
import su.afk.yummy.tv.feature.settings.resources.settings_home_block_announcements
import su.afk.yummy.tv.feature.settings.resources.settings_home_block_collections
import su.afk.yummy.tv.feature.settings.resources.settings_home_block_continue_watching
import su.afk.yummy.tv.feature.settings.resources.settings_home_block_hero
import su.afk.yummy.tv.feature.settings.resources.settings_home_block_hidden
import su.afk.yummy.tv.feature.settings.resources.settings_home_block_my_new_episodes
import su.afk.yummy.tv.feature.settings.resources.settings_home_block_new_releases
import su.afk.yummy.tv.feature.settings.resources.settings_home_block_new_titles
import su.afk.yummy.tv.feature.settings.resources.settings_home_block_quick_actions
import su.afk.yummy.tv.feature.settings.resources.settings_home_block_recommendations
import su.afk.yummy.tv.feature.settings.resources.settings_home_block_shown
import su.afk.yummy.tv.feature.settings.resources.settings_home_blocks_hint
import su.afk.yummy.tv.feature.settings.resources.settings_home_blocks_reset
import su.afk.yummy.tv.feature.settings.resources.settings_home_blocks_title
import su.afk.yummy.tv.feature.settings.resources.settings_library_tab_completed
import su.afk.yummy.tv.feature.settings.resources.settings_library_tab_continue_watching
import su.afk.yummy.tv.feature.settings.resources.settings_library_tab_dropped
import su.afk.yummy.tv.feature.settings.resources.settings_library_tab_favorites
import su.afk.yummy.tv.feature.settings.resources.settings_library_tab_history
import su.afk.yummy.tv.feature.settings.resources.settings_library_tab_planned
import su.afk.yummy.tv.feature.settings.resources.settings_library_tab_postponed
import su.afk.yummy.tv.feature.settings.resources.settings_library_tab_watching
import su.afk.yummy.tv.feature.settings.resources.settings_library_tabs_order
import su.afk.yummy.tv.feature.settings.resources.settings_library_tabs_order_hint
import su.afk.yummy.tv.feature.settings.resources.settings_library_tabs_reset

enum class SettingsStructureKind { HOME_BLOCKS, DETAILS_SECTIONS, LIBRARY_TAB_ORDER }

@Composable
fun SettingsStructureDesktopScreen(
    kind: SettingsStructureKind,
    state: SettingsState.State,
    onEvent: (SettingsState.Event) -> Unit,
    onBack: () -> Unit,
) {
    val homeBlocks = state.homeBlocks
    val detailsSections = state.detailsSections
    val libraryTabs = state.libraryTabOrder
    val title = when (kind) {
        SettingsStructureKind.HOME_BLOCKS -> Res.string.settings_home_blocks_title
        SettingsStructureKind.DETAILS_SECTIONS -> Res.string.settings_details_sections_title
        SettingsStructureKind.LIBRARY_TAB_ORDER -> Res.string.settings_library_tabs_order
    }
    val hint = when (kind) {
        SettingsStructureKind.HOME_BLOCKS -> Res.string.settings_home_blocks_hint
        SettingsStructureKind.DETAILS_SECTIONS -> Res.string.settings_details_sections_hint
        SettingsStructureKind.LIBRARY_TAB_ORDER -> Res.string.settings_library_tabs_order_hint
    }
    BaseDesktopScreen(
        topBar = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onClick = onBack, modifier = Modifier.testTag("settingsStructureBack")) {
                    Text(stringResource(DesktopRes.string.desktop_back))
                }
                Text(stringResource(title), style = MaterialTheme.typography.headlineSmall)
            }
        },
    ) {
        LazyColumn(
            Modifier.fillMaxSize().padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { Text(stringResource(hint), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            when (kind) {
                SettingsStructureKind.HOME_BLOCKS -> {
                    item {
                        OutlinedButton(onClick = { onEvent(SettingsState.Event.HomeBlocksReset) }, modifier = Modifier.testTag("resetHomeBlocks")) {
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
                            status = stringResource(if (item.enabled) Res.string.settings_home_block_shown else Res.string.settings_home_block_hidden),
                        )
                    }
                }
                SettingsStructureKind.DETAILS_SECTIONS -> {
                    item {
                        OutlinedButton(onClick = { onEvent(SettingsState.Event.DetailsSectionsReset) }, modifier = Modifier.testTag("resetDetailsSections")) {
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
                SettingsStructureKind.LIBRARY_TAB_ORDER -> {
                    item {
                        OutlinedButton(onClick = { onEvent(SettingsState.Event.LibraryTabOrderReset) }, modifier = Modifier.testTag("resetLibraryTabOrder")) {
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
        }
    }
}

@Composable
private fun StructureRow(
    title: String,
    index: Int,
    lastIndex: Int,
    enabled: Boolean,
    tag: String,
    onEnabled: (Boolean) -> Unit,
    onMove: (Int) -> Unit,
    status: String? = null,
) {
    Row(
        Modifier.fillMaxWidth().testTag(tag).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("${index + 1}.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(Modifier.weight(1f)) {
            Text(title)
            status?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Switch(checked = enabled, onCheckedChange = onEnabled, modifier = Modifier.testTag("${tag}_enabled"))
        OutlinedButton(onClick = { onMove(-1) }, modifier = Modifier.testTag("${tag}_up"), enabled = index > 0) { Text("↑") }
        OutlinedButton(onClick = { onMove(1) }, modifier = Modifier.testTag("${tag}_down"), enabled = index < lastIndex) { Text("↓") }
    }
}

private fun <T> List<T>.move(index: Int, delta: Int): List<T> {
    val target = index + delta
    if (target !in indices) return this
    return toMutableList().also { items ->
        val current = items[index]
        items[index] = items[target]
        items[target] = current
    }
}

private fun homeBlockLabel(kind: HomeBlockKind): StringResource = when (kind) {
    HomeBlockKind.HERO -> Res.string.settings_home_block_hero
    HomeBlockKind.CONTINUE_WATCHING -> Res.string.settings_home_block_continue_watching
    HomeBlockKind.MY_NEW_EPISODES -> Res.string.settings_home_block_my_new_episodes
    HomeBlockKind.NEW_RELEASES -> Res.string.settings_home_block_new_releases
    HomeBlockKind.NEW_TITLES -> Res.string.settings_home_block_new_titles
    HomeBlockKind.RECOMMENDATIONS -> Res.string.settings_home_block_recommendations
    HomeBlockKind.ANNOUNCEMENTS -> Res.string.settings_home_block_announcements
    HomeBlockKind.COLLECTIONS -> Res.string.settings_home_block_collections
    HomeBlockKind.QUICK_ACTIONS -> Res.string.settings_home_block_quick_actions
}

private fun detailsLabel(kind: DetailsSectionKind): StringResource = when (kind) {
    DetailsSectionKind.INFO -> Res.string.settings_details_section_info
    DetailsSectionKind.DESCRIPTION -> Res.string.settings_details_section_description
    DetailsSectionKind.SCREENSHOTS -> Res.string.settings_details_section_screenshots
    DetailsSectionKind.VIDEO -> Res.string.settings_details_section_video
    DetailsSectionKind.RATING -> Res.string.settings_details_section_rating
    DetailsSectionKind.UNIVERSE -> Res.string.settings_details_section_universe
    DetailsSectionKind.SIMILAR -> Res.string.settings_details_section_similar
    DetailsSectionKind.COLLECTIONS -> Res.string.settings_details_section_collections
    DetailsSectionKind.REVIEWS -> Res.string.settings_details_section_reviews
    DetailsSectionKind.COMMENTS -> Res.string.settings_details_section_comments
}

private fun libraryTabLabel(tab: LibraryTabKind): StringResource = when (tab) {
    LibraryTabKind.HISTORY -> Res.string.settings_library_tab_history
    LibraryTabKind.CONTINUE_WATCHING -> Res.string.settings_library_tab_continue_watching
    LibraryTabKind.WATCHING -> Res.string.settings_library_tab_watching
    LibraryTabKind.PLANNED -> Res.string.settings_library_tab_planned
    LibraryTabKind.COMPLETED -> Res.string.settings_library_tab_completed
    LibraryTabKind.POSTPONED -> Res.string.settings_library_tab_postponed
    LibraryTabKind.DROPPED -> Res.string.settings_library_tab_dropped
    LibraryTabKind.FAVORITES -> Res.string.settings_library_tab_favorites
}
