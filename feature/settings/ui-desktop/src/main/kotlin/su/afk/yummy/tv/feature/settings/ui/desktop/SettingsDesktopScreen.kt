package su.afk.yummy.tv.feature.settings.ui.desktop

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import su.afk.yummy.tv.core.designsystem.desktop.desktop_playback
import su.afk.yummy.tv.core.designsystem.desktop.desktop_update_open_releases
import su.afk.yummy.tv.core.designsystem.desktop.desktop_updates_title
import su.afk.yummy.tv.core.designsystem.desktop.settings_app
import su.afk.yummy.tv.core.designsystem.desktop.settings_title
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.navigator.SettingsCategory
import su.afk.yummy.tv.feature.settings.resources.Res as SettingsRes
import su.afk.yummy.tv.feature.settings.resources.settings_category_storage
import su.afk.yummy.tv.feature.settings.resources.settings_details_sections_title
import su.afk.yummy.tv.feature.settings.resources.settings_home_blocks_title
import su.afk.yummy.tv.feature.settings.resources.settings_library_tabs_order
import su.afk.yummy.tv.feature.settings.resources.settings_structure_title
import su.afk.yummy.tv.feature.settings.ui.desktop.utils.desktopIcon
import su.afk.yummy.tv.feature.settings.ui.desktop.utils.desktopLabel
import su.afk.yummy.tv.feature.settings.ui.desktop.view.SettingsCard
import su.afk.yummy.tv.feature.settings.ui.desktop.view.SettingsListRow

@Composable
fun SettingsDesktopScreen(
    state: SettingsState.State,
    effect: Flow<SettingsState.Effect>,
    onEvent: (SettingsState.Event) -> Unit,
) {
    val scrollState = rememberScrollState()
    val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)

    BaseDesktopScreen(
        topBar = {
            Text(
                text = stringResource(DesktopRes.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
            )
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .widthIn(max = 880.dp)
                    .verticalScroll(scrollState)
                    .padding(end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                SettingsCard(title = stringResource(DesktopRes.string.settings_app)) {
                    val primaryCategories = listOf(
                        SettingsCategory.GENERAL,
                        SettingsCategory.APPEARANCE,
                        SettingsCategory.NOTIFICATIONS,
                    )
                    primaryCategories.forEachIndexed { index, category ->
                        if (index > 0) HorizontalDivider(color = dividerColor)
                        SettingsListRow(
                            title = stringResource(category.desktopLabel()),
                            icon = category.desktopIcon(),
                            onClick = { onEvent(SettingsState.Event.CategorySelected(category)) },
                            modifier = Modifier.testTag("settingsCategory_${category.name}"),
                        )
                    }
                }

                SettingsCard(title = stringResource(DesktopRes.string.desktop_playback)) {
                    val playbackCategories = listOf(
                        SettingsCategory.PLAYER,
                        SettingsCategory.PLAYBACK,
                        SettingsCategory.WATCH_PROGRESS,
                    )
                    playbackCategories.forEachIndexed { index, category ->
                        if (index > 0) HorizontalDivider(color = dividerColor)
                        SettingsListRow(
                            title = stringResource(category.desktopLabel()),
                            icon = category.desktopIcon(),
                            onClick = { onEvent(SettingsState.Event.CategorySelected(category)) },
                            modifier = Modifier.testTag("settingsCategory_${category.name}"),
                        )
                    }
                }

                SettingsCard(title = stringResource(SettingsRes.string.settings_structure_title)) {
                    SettingsListRow(
                        title = stringResource(SettingsRes.string.settings_home_blocks_title),
                        icon = DesktopIcons.Home,
                        onClick = { onEvent(SettingsState.Event.HomeBlocksSelected) },
                        modifier = Modifier.testTag("openHomeBlocksSettings"),
                    )
                    HorizontalDivider(color = dividerColor)
                    SettingsListRow(
                        title = stringResource(SettingsRes.string.settings_details_sections_title),
                        icon = DesktopIcons.Article,
                        onClick = { onEvent(SettingsState.Event.DetailsSectionsSelected) },
                        modifier = Modifier.testTag("openDetailsSectionsSettings"),
                    )
                    HorizontalDivider(color = dividerColor)
                    SettingsListRow(
                        title = stringResource(SettingsRes.string.settings_library_tabs_order),
                        icon = DesktopIcons.Library,
                        onClick = { onEvent(SettingsState.Event.LibraryTabOrderSelected) },
                        modifier = Modifier.testTag("openLibraryTabOrderSettings"),
                    )
                }

                SettingsCard(title = stringResource(SettingsRes.string.settings_category_storage)) {
                    val networkCategories = listOf(
                        SettingsCategory.STORAGE,
                        SettingsCategory.TORRENT,
                        SettingsCategory.API,
                    )
                    networkCategories.forEachIndexed { index, category ->
                        if (index > 0) HorizontalDivider(color = dividerColor)
                        SettingsListRow(
                            title = stringResource(category.desktopLabel()),
                            icon = category.desktopIcon(),
                            onClick = { onEvent(SettingsState.Event.CategorySelected(category)) },
                            modifier = Modifier.testTag("settingsCategory_${category.name}"),
                        )
                    }
                }

                SettingsCard(title = stringResource(DesktopRes.string.desktop_updates_title)) {
                    SettingsListRow(
                        title = stringResource(DesktopRes.string.desktop_update_open_releases),
                        icon = DesktopIcons.Refresh,
                        onClick = { onEvent(SettingsState.Event.ReleaseHistorySelected) },
                        modifier = Modifier.testTag("openUpdateHistory"),
                    )
                    HorizontalDivider(color = dividerColor)
                    SettingsListRow(
                        title = stringResource(SettingsCategory.ABOUT.desktopLabel()),
                        icon = SettingsCategory.ABOUT.desktopIcon(),
                        onClick = { onEvent(SettingsState.Event.CategorySelected(SettingsCategory.ABOUT)) },
                        modifier = Modifier.testTag("settingsCategory_${SettingsCategory.ABOUT.name}"),
                    )
                }
            }
            VerticalScrollbar(
                adapter = rememberScrollbarAdapter(scrollState),
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            )
        }
    }
}
