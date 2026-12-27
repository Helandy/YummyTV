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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes
import su.afk.yummy.tv.core.designsystem.desktop.desktop_update_open_releases
import su.afk.yummy.tv.core.designsystem.desktop.desktop_updates_title
import su.afk.yummy.tv.core.designsystem.desktop.settings_app
import su.afk.yummy.tv.core.designsystem.desktop.settings_title
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.ui.desktop.utils.desktopLabel
import su.afk.yummy.tv.feature.settings.ui.desktop.view.SettingsCard
import su.afk.yummy.tv.feature.settings.navigator.SettingsCategory
import su.afk.yummy.tv.feature.settings.resources.Res as SettingsRes
import su.afk.yummy.tv.feature.settings.resources.settings_details_sections_title
import su.afk.yummy.tv.feature.settings.resources.settings_home_blocks_title
import su.afk.yummy.tv.feature.settings.resources.settings_library_tabs_order
import su.afk.yummy.tv.feature.settings.resources.settings_structure_title

@Composable
fun SettingsDesktopScreen(
    state: SettingsState.State,
    effect: Flow<SettingsState.Effect>,
    onEvent: (SettingsState.Event) -> Unit,
) {
    val scrollState = rememberScrollState()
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
                    .widthIn(max = 760.dp)
                    .verticalScroll(scrollState)
                    .padding(end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                SettingsCard(title = stringResource(DesktopRes.string.settings_app)) {
                    listOf(
                        SettingsCategory.GENERAL,
                        SettingsCategory.APPEARANCE,
                        SettingsCategory.PLAYER,
                        SettingsCategory.PLAYBACK,
                        SettingsCategory.WATCH_PROGRESS,
                        SettingsCategory.STORAGE,
                        SettingsCategory.NOTIFICATIONS,
                        SettingsCategory.TORRENT,
                        SettingsCategory.API,
                        SettingsCategory.ABOUT,
                    ).forEach { category ->
                        TextButton(
                            onClick = { onEvent(SettingsState.Event.CategorySelected(category)) },
                            modifier = Modifier.testTag("settingsCategory_${category.name}"),
                        ) { Text(stringResource(category.desktopLabel())) }
                    }
                }
                SettingsCard(title = stringResource(SettingsRes.string.settings_structure_title)) {
                    OutlinedButton(onClick = { onEvent(SettingsState.Event.HomeBlocksSelected) }, modifier = Modifier.testTag("openHomeBlocksSettings")) {
                        Text(stringResource(SettingsRes.string.settings_home_blocks_title))
                    }
                    OutlinedButton(onClick = { onEvent(SettingsState.Event.DetailsSectionsSelected) }, modifier = Modifier.testTag("openDetailsSectionsSettings")) {
                        Text(stringResource(SettingsRes.string.settings_details_sections_title))
                    }
                    OutlinedButton(onClick = { onEvent(SettingsState.Event.LibraryTabOrderSelected) }, modifier = Modifier.testTag("openLibraryTabOrderSettings")) {
                        Text(stringResource(SettingsRes.string.settings_library_tabs_order))
                    }
                }
                SettingsCard(title = stringResource(DesktopRes.string.desktop_updates_title)) {
                    OutlinedButton(onClick = { onEvent(SettingsState.Event.ReleaseHistorySelected) }, modifier = Modifier.testTag("openUpdateHistory")) {
                        Text(stringResource(DesktopRes.string.desktop_update_open_releases))
                    }
                }
            }
            VerticalScrollbar(
                adapter = rememberScrollbarAdapter(scrollState),
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            )
        }
    }
}
