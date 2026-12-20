package su.afk.yummy.tv.feature.settings.desktop

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopFileDialog
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes
import su.afk.yummy.tv.core.designsystem.desktop.desktop_update_open_releases
import su.afk.yummy.tv.core.designsystem.desktop.desktop_updates_title
import su.afk.yummy.tv.core.designsystem.desktop.settings_app
import su.afk.yummy.tv.core.designsystem.desktop.settings_base
import su.afk.yummy.tv.core.designsystem.desktop.settings_browse
import su.afk.yummy.tv.core.designsystem.desktop.settings_card_size
import su.afk.yummy.tv.core.designsystem.desktop.settings_downloads
import su.afk.yummy.tv.core.designsystem.desktop.settings_header
import su.afk.yummy.tv.core.designsystem.desktop.settings_hint
import su.afk.yummy.tv.core.designsystem.desktop.settings_invalid
import su.afk.yummy.tv.core.designsystem.desktop.settings_key
import su.afk.yummy.tv.core.designsystem.desktop.settings_language
import su.afk.yummy.tv.core.designsystem.desktop.settings_mirror
import su.afk.yummy.tv.core.designsystem.desktop.settings_quality
import su.afk.yummy.tv.core.designsystem.desktop.settings_save
import su.afk.yummy.tv.core.designsystem.desktop.settings_success
import su.afk.yummy.tv.core.designsystem.desktop.settings_theme
import su.afk.yummy.tv.core.designsystem.desktop.settings_title
import su.afk.yummy.tv.core.designsystem.resources.Res as ThemeRes
import su.afk.yummy.tv.core.designsystem.resources.palette_title
import su.afk.yummy.tv.core.designsystem.theme.accentColor
import su.afk.yummy.tv.core.designsystem.theme.displayNameRes
import su.afk.yummy.tv.core.model.settings.TorrServerCheckResult
import su.afk.yummy.tv.core.model.settings.TorrentIndexer
import su.afk.yummy.tv.core.model.settings.TorrentSettings
import su.afk.yummy.tv.domain.settings.model.ClientOptions
import su.afk.yummy.tv.feature.settings.ClientSettingsEffect
import su.afk.yummy.tv.feature.settings.ClientSettingsEvent
import su.afk.yummy.tv.feature.settings.ClientSettingsState
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.desktop.utils.languageLabelRes
import su.afk.yummy.tv.feature.settings.desktop.utils.qualityLabelRes
import su.afk.yummy.tv.feature.settings.desktop.utils.themeLabelRes
import su.afk.yummy.tv.feature.settings.desktop.view.Choice
import su.afk.yummy.tv.feature.settings.desktop.view.DesktopPreferencesCard
import su.afk.yummy.tv.feature.settings.desktop.view.Field
import su.afk.yummy.tv.feature.settings.desktop.view.SettingsCard
import su.afk.yummy.tv.feature.settings.resources.Res as SettingsRes
import su.afk.yummy.tv.feature.settings.resources.settings_details_sections_title
import su.afk.yummy.tv.feature.settings.resources.settings_home_blocks_title
import su.afk.yummy.tv.feature.settings.resources.settings_library_tabs_order
import su.afk.yummy.tv.feature.settings.resources.settings_structure_title

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsDesktopScreen(
    settingsState: SettingsState.State,
    onSettingsEvent: (SettingsState.Event) -> Unit,
    probeTorrent: suspend (TorrentSettings, TorrentIndexer?) -> TorrServerCheckResult,
    cacheSize: suspend () -> String,
    shareDiagnostics: suspend () -> Unit,
    clearCaches: suspend () -> Unit,
    saveLog: suspend (String) -> Unit,
    state: ClientSettingsState,
    effect: Flow<ClientSettingsEffect>,
    onEvent: (ClientSettingsEvent) -> Unit,
    onHomeBlocks: () -> Unit = {},
    onDetailsSections: () -> Unit = {},
    onLibraryTabOrder: () -> Unit = {},
    onUpdate: () -> Unit = {},
) {
    val draft = state.draft
    val scrollState = rememberScrollState()
    val darkSurface = MaterialTheme.colorScheme.background.luminance() < 0.5f

    LaunchedEffect(effect) {
        effect.collect { action ->
            when (action) {
                is ClientSettingsEffect.PickDownloadFolder -> {
                    DesktopFileDialog.pickDirectory(action.initialPath)?.let { path ->
                        onEvent(ClientSettingsEvent.DownloadFolderChanged(path))
                    }
                }
            }
        }
    }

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
                SettingsCard(title = stringResource(DesktopRes.string.settings_theme)) {
                    Choice(
                        items = ClientOptions.themes,
                        selected = draft.theme,
                        labelOf = ::themeLabelRes,
                        choose = { onEvent(ClientSettingsEvent.ThemeChanged(it)) },
                    )
                    Text(
                        text = stringResource(ThemeRes.string.palette_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ClientOptions.palettes.forEach { palette ->
                            FilterChip(
                                selected = draft.palette == palette,
                                onClick = { onEvent(ClientSettingsEvent.PaletteChanged(palette)) },
                                label = { Text(stringResource(palette.displayNameRes())) },
                                leadingIcon = {
                                    Box(
                                        Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(palette.accentColor(darkSurface)),
                                    )
                                },
                                modifier = Modifier.testTag("settings_palette_${palette.name}"),
                            )
                        }
                    }
                }

                SettingsCard(title = stringResource(DesktopRes.string.settings_quality)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(DesktopRes.string.settings_card_size), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "${draft.cardSize} dp",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Slider(
                        value = draft.cardSize.toFloat(),
                        onValueChange = { onEvent(ClientSettingsEvent.CardSizeChanged(it.roundToInt())) },
                        modifier = Modifier.testTag("settingsCardSize"),
                        valueRange = 116f..280f,
                    )
                    Choice(
                        items = ClientOptions.qualities,
                        selected = draft.posterSize,
                        labelOf = ::qualityLabelRes,
                        choose = { onEvent(ClientSettingsEvent.PosterSizeChanged(it)) },
                    )
                    Text(
                        text = stringResource(DesktopRes.string.settings_language),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Choice(
                        items = ClientOptions.languages,
                        selected = draft.language,
                        labelOf = ::languageLabelRes,
                        choose = { onEvent(ClientSettingsEvent.LanguageChanged(it)) },
                    )
                }

                SettingsCard(title = stringResource(DesktopRes.string.settings_downloads)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = draft.downloadFolder,
                            onValueChange = { onEvent(ClientSettingsEvent.DownloadFolderChanged(it)) },
                            modifier = Modifier.weight(1f).testTag("settings_downloads"),
                            singleLine = true,
                            label = { Text(stringResource(DesktopRes.string.settings_downloads)) },
                        )
                        OutlinedButton(
                            onClick = { onEvent(ClientSettingsEvent.BrowseDownloadFolderClicked) },
                            modifier = Modifier.testTag("settingsBrowse"),
                        ) {
                            Text(stringResource(DesktopRes.string.settings_browse))
                        }
                    }
                }

                SettingsCard(title = stringResource(SettingsRes.string.settings_structure_title)) {
                    OutlinedButton(onClick = onHomeBlocks, modifier = Modifier.testTag("openHomeBlocksSettings")) {
                        Text(stringResource(SettingsRes.string.settings_home_blocks_title))
                    }
                    OutlinedButton(onClick = onDetailsSections, modifier = Modifier.testTag("openDetailsSectionsSettings")) {
                        Text(stringResource(SettingsRes.string.settings_details_sections_title))
                    }
                    OutlinedButton(onClick = onLibraryTabOrder, modifier = Modifier.testTag("openLibraryTabOrderSettings")) {
                        Text(stringResource(SettingsRes.string.settings_library_tabs_order))
                    }
                }

                DesktopPreferencesCard(
                    state = settingsState,
                    onEvent = onSettingsEvent,
                    probeTorrent = probeTorrent,
                    cacheSize = cacheSize,
                    shareDiagnostics = shareDiagnostics,
                    clearCaches = clearCaches,
                    saveLog = saveLog,
                )
                SettingsCard(title = stringResource(DesktopRes.string.desktop_updates_title)) {
                    OutlinedButton(onClick = onUpdate, modifier = Modifier.testTag("openUpdateHistory")) {
                        Text(stringResource(DesktopRes.string.desktop_update_open_releases))
                    }
                }

                SettingsCard(title = stringResource(DesktopRes.string.settings_mirror)) {
                    Text(
                        text = stringResource(DesktopRes.string.settings_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Field("base", DesktopRes.string.settings_base, draft.mirrorBaseUrl) {
                        onEvent(ClientSettingsEvent.MirrorBaseUrlChanged(it))
                    }
                    Field("header", DesktopRes.string.settings_header, draft.mirrorHeaderName) {
                        onEvent(ClientSettingsEvent.MirrorHeaderNameChanged(it))
                    }
                    Field("key", DesktopRes.string.settings_key, draft.mirrorToken, true) {
                        onEvent(ClientSettingsEvent.MirrorTokenChanged(it))
                    }
                    Field("app", DesktopRes.string.settings_app, draft.applicationToken, true) {
                        onEvent(ClientSettingsEvent.ApplicationTokenChanged(it))
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Button({ onEvent(ClientSettingsEvent.SaveClicked) }, Modifier.testTag("settingsSave")) {
                        Text(stringResource(DesktopRes.string.settings_save))
                    }
                    state.result?.let { result ->
                        val isInvalid = result == ClientSettingsState.Result.Invalid
                        Text(
                            text = stringResource(if (isInvalid) DesktopRes.string.settings_invalid else DesktopRes.string.settings_success),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isInvalid) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        )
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
