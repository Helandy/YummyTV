package su.afk.yummy.tv.feature.settings.ui.desktop.category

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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.LocalPlatformContext
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import org.koin.mp.KoinPlatform
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopFileDialog
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPrimaryPill
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSettingsDiagnostics
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSquareIconButton
import su.afk.yummy.tv.core.designsystem.desktop.DesktopTonalPill
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_empty
import su.afk.yummy.tv.core.designsystem.desktop.desktop_theme_system
import su.afk.yummy.tv.core.designsystem.desktop.interface_language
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
import su.afk.yummy.tv.core.designsystem.resources.palette_title
import su.afk.yummy.tv.core.designsystem.theme.accentColor
import su.afk.yummy.tv.core.designsystem.theme.displayNameRes
import su.afk.yummy.tv.core.di.LocalAppKoin
import su.afk.yummy.tv.core.model.settings.TorrServerChecker
import su.afk.yummy.tv.domain.settings.model.ClientOptions
import su.afk.yummy.tv.feature.settings.ClientSettingsEffect
import su.afk.yummy.tv.feature.settings.ClientSettingsEvent
import su.afk.yummy.tv.feature.settings.ClientSettingsState
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.navigator.SettingsCategory
import su.afk.yummy.tv.feature.settings.resources.settings_yani_application_token_auto_create
import su.afk.yummy.tv.feature.settings.resources.settings_yani_application_token_auto_create_error
import su.afk.yummy.tv.feature.settings.resources.settings_yani_application_token_auto_creating
import su.afk.yummy.tv.feature.settings.ui.desktop.utils.cacheSize
import su.afk.yummy.tv.feature.settings.ui.desktop.utils.clearCaches
import su.afk.yummy.tv.feature.settings.ui.desktop.utils.desktopLabel
import su.afk.yummy.tv.feature.settings.ui.desktop.utils.languageLabelRes
import su.afk.yummy.tv.feature.settings.ui.desktop.utils.probeWithChecker
import su.afk.yummy.tv.feature.settings.ui.desktop.utils.qualityLabelRes
import su.afk.yummy.tv.feature.settings.ui.desktop.utils.themeLabelRes
import su.afk.yummy.tv.feature.settings.ui.desktop.view.Choice
import su.afk.yummy.tv.feature.settings.ui.desktop.view.DesktopPlaybackPreferencesCard
import su.afk.yummy.tv.feature.settings.ui.desktop.view.DesktopPreferencesCard
import su.afk.yummy.tv.feature.settings.ui.desktop.view.Field
import su.afk.yummy.tv.feature.settings.ui.desktop.view.SettingsCard
import su.afk.yummy.tv.feature.settings.ui.desktop.view.WatchProgressPreferences
import kotlin.math.roundToInt
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes
import su.afk.yummy.tv.core.designsystem.resources.Res as ThemeRes
import su.afk.yummy.tv.feature.settings.resources.Res as SettingsRes

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsCategoryDesktopScreen(
    category: SettingsCategory,
    settingsState: SettingsState.State,
    onSettingsEvent: (SettingsState.Event) -> Unit,
    state: ClientSettingsState,
    effect: Flow<ClientSettingsEffect>,
    onEvent: (ClientSettingsEvent) -> Unit,
) {
    val koin = LocalAppKoin.current ?: KoinPlatform.getKoin()
    val diagnostics = remember(koin) { koin.get<DesktopSettingsDiagnostics>() }
    val checker = remember(koin) { koin.getOrNull<TorrServerChecker>() }
    val context = LocalPlatformContext.current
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                DesktopSquareIconButton(
                    icon = DesktopIcons.Back,
                    contentDescription = stringResource(DesktopRes.string.desktop_back),
                    onClick = { onSettingsEvent(SettingsState.Event.BackSelected) },
                    size = 42.dp,
                    modifier = Modifier.testTag("settingsCategoryBack"),
                )
                Text(
                    text = stringResource(category.desktopLabel()),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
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
                if (category == SettingsCategory.APPEARANCE) {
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
                            Text(
                                stringResource(DesktopRes.string.settings_card_size),
                                style = MaterialTheme.typography.bodyMedium,
                            )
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
                    }

                    SettingsCard(title = stringResource(DesktopRes.string.interface_language)) {
                        Choice(
                            items = ClientOptions.interfaceLanguages,
                            selected = draft.interfaceLanguage,
                            labelOf = {
                                if (it ==
                                    "system"
                                ) {
                                    DesktopRes.string.desktop_theme_system
                                } else {
                                    languageLabelRes(it)
                                }
                            },
                            choose = { onEvent(ClientSettingsEvent.InterfaceLanguageChanged(it)) },
                            tagPrefix = "interfaceLanguage",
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
                }
                if (category == SettingsCategory.STORAGE) {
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
                            DesktopTonalPill(
                                text = stringResource(DesktopRes.string.settings_browse),
                                icon = DesktopIcons.Folder,
                                onClick = { onEvent(ClientSettingsEvent.BrowseDownloadFolderClicked) },
                                height = 44.dp,
                                modifier = Modifier.testTag("settingsBrowse"),
                            )
                        }
                    }
                }
                if (category == SettingsCategory.API) {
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
                        if (settingsState.isYaniSignedIn) {
                            DesktopTonalPill(
                                text = stringResource(
                                    if (settingsState.isCreatingYaniAppToken) {
                                        SettingsRes.string.settings_yani_application_token_auto_creating
                                    } else {
                                        SettingsRes.string.settings_yani_application_token_auto_create
                                    },
                                ),
                                enabled = !settingsState.isCreatingYaniAppToken,
                                onClick = {
                                    onSettingsEvent(SettingsState.Event.YaniApplicationTokenAutoCreateSelected)
                                },
                                height = 38.dp,
                                modifier = Modifier.testTag("settingsAutoCreateAppToken"),
                            )
                        }
                        settingsState.yaniAppTokenCreationError?.let { error ->
                            Text(
                                text = error.ifBlank {
                                    stringResource(SettingsRes.string.settings_yani_application_token_auto_create_error)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        LaunchedEffect(settingsState.yaniApplicationToken, settingsState.isYaniApplicationTokenCustom) {
                            if (settingsState.isYaniApplicationTokenCustom &&
                                draft.applicationToken != settingsState.yaniApplicationToken
                            ) {
                                onEvent(ClientSettingsEvent.ApplicationTokenChanged(settingsState.yaniApplicationToken))
                            }
                        }
                    }
                }
                if (category in listOf(SettingsCategory.APPEARANCE, SettingsCategory.STORAGE, SettingsCategory.API)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        DesktopPrimaryPill(
                            text = stringResource(DesktopRes.string.settings_save),
                            icon = DesktopIcons.Check,
                            onClick = { onEvent(ClientSettingsEvent.SaveClicked) },
                            height = 42.dp,
                            modifier = Modifier.testTag("settingsSave"),
                        )
                        state.result?.let { result ->
                            val isInvalid = result == ClientSettingsState.Result.Invalid
                            Text(
                                text = stringResource(
                                    if (isInvalid) {
                                        DesktopRes.string.settings_invalid
                                    } else {
                                        DesktopRes.string.settings_success
                                    },
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isInvalid) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                            )
                        }
                    }
                }
                when (category) {
                    SettingsCategory.API -> Unit
                    SettingsCategory.WATCH_PROGRESS -> WatchProgressPreferences(settingsState, onSettingsEvent)
                    SettingsCategory.PLAYER, SettingsCategory.PLAYBACK ->
                        DesktopPlaybackPreferencesCard(category, settingsState, onSettingsEvent)
                    SettingsCategory.SUBTITLES ->
                        Text(stringResource(DesktopRes.string.desktop_empty))
                    else -> DesktopPreferencesCard(
                        category = category,
                        state = settingsState,
                        onEvent = onSettingsEvent,
                        probeTorrent = { draft, indexer -> probeWithChecker(checker, draft, indexer) },
                        cacheSize = { cacheSize(context) },
                        clearCaches = { clearCaches(context, diagnostics) },
                        shareDiagnostics = diagnostics::shareDiagnostics,
                        saveLog = diagnostics::saveLog,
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
