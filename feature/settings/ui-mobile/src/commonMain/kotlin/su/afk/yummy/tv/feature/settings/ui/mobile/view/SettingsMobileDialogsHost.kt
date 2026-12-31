package su.afk.yummy.tv.feature.settings.ui.mobile.view

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.model.settings.BackgroundStyle
import su.afk.yummy.tv.core.model.settings.MobileNavigationBarStyle
import su.afk.yummy.tv.core.model.settings.NavTransitionStyle
import su.afk.yummy.tv.core.model.settings.TorrentSort
import su.afk.yummy.tv.core.model.settings.NewEpisodesSource
import su.afk.yummy.tv.core.model.settings.PlayerOrientationMode
import su.afk.yummy.tv.core.model.settings.PlayerSubtitleBackground
import su.afk.yummy.tv.core.model.settings.PlayerSubtitleEdge
import su.afk.yummy.tv.core.model.settings.PlayerSubtitleTextColor
import su.afk.yummy.tv.core.model.settings.AppInterfaceLanguage
import su.afk.yummy.tv.core.model.settings.YaniContentLanguage
import su.afk.yummy.tv.core.preferences.interface_mode.AppInterfaceMode
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.ui.mobile.model.SettingsMobilePicker
import su.afk.yummy.tv.feature.settings.ui.mobile.model.SettingsMobilePickerOption
import su.afk.yummy.tv.feature.settings.ui.mobile.utils.hint
import su.afk.yummy.tv.feature.settings.ui.mobile.utils.icon
import su.afk.yummy.tv.feature.settings.ui.mobile.utils.label
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_content_language_title
import su.afk.yummy.tv.feature.settings.resources.settings_interface_language_title
import su.afk.yummy.tv.feature.settings.resources.settings_interface_type
import su.afk.yummy.tv.feature.settings.resources.settings_mobile_navigation_bar_title
import su.afk.yummy.tv.feature.settings.resources.settings_nav_transition_title
import su.afk.yummy.tv.feature.settings.resources.settings_new_episodes_sources_title
import su.afk.yummy.tv.feature.settings.resources.settings_player_orientation_title
import su.afk.yummy.tv.feature.settings.resources.settings_subtitle_color_title
import su.afk.yummy.tv.feature.settings.resources.settings_subtitle_edge_title
import su.afk.yummy.tv.feature.settings.resources.settings_tab_background
import su.afk.yummy.tv.feature.settings.resources.settings_tab_theme
import su.afk.yummy.tv.feature.settings.resources.settings_torrent_sort_title
import su.afk.yummy.tv.core.designsystem.theme.previewColor
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.availableAppThemes
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.color
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.hint
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.icon
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.label

/** Состояние шторок и диалогов, общее для всех категорий мобильных настроек. */
@Stable
internal class SettingsMobileDialogs {
    var activePicker by mutableStateOf<SettingsMobilePicker?>(null)
    var pendingInterfaceMode by mutableStateOf<AppInterfaceMode?>(null)
    var showCacheStorage by mutableStateOf(false)
}

@Composable
internal fun rememberSettingsMobileDialogs(): SettingsMobileDialogs = remember { SettingsMobileDialogs() }

@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun SettingsMobileDialogsHost(
    dialogs: SettingsMobileDialogs,
    state: SettingsState.State,
    onEvent: (SettingsState.Event) -> Unit,
) {
    when (dialogs.activePicker) {
        SettingsMobilePicker.NEW_EPISODES_SOURCES -> SettingsMobileMultiPickerSheet(
            title = stringResource(Res.string.settings_new_episodes_sources_title),
            selectedValues = state.newEpisodesSources,
            options = NewEpisodesSource.entries.map {
                SettingsMobilePickerOption(
                    value = it,
                    label = it.label(),
                    icon = it.icon(),
                    iconColor = it.color(),
                )
            },
            onDismiss = { dialogs.activePicker = null },
            onToggle = { onEvent(SettingsState.Event.NewEpisodesSourceToggled(it)) },
        )

        SettingsMobilePicker.INTERFACE_MODE -> SettingsMobilePickerSheet(
            title = stringResource(Res.string.settings_interface_type),
            selectedValue = state.interfaceMode,
            options = AppInterfaceMode.entries.map {
                SettingsMobilePickerOption(
                    it,
                    it.label(),
                )
            },
            onDismiss = { dialogs.activePicker = null },
            onSelected = { selectedMode ->
                dialogs.activePicker = null
                if (selectedMode != state.interfaceMode) {
                    dialogs.pendingInterfaceMode = selectedMode
                }
            },
        )

        SettingsMobilePicker.THEME -> SettingsMobilePickerSheet(
            title = stringResource(Res.string.settings_tab_theme),
            selectedValue = state.appTheme,
            options = availableAppThemes.map {
                SettingsMobilePickerOption(
                    it,
                    it.label(),
                    it.hint(),
                    labelColor = it.previewColor(),
                )
            },
            onDismiss = { dialogs.activePicker = null },
            onSelected = {
                onEvent(SettingsState.Event.AppThemeSelected(it))
                dialogs.activePicker = null
            },
        )

        SettingsMobilePicker.BACKGROUND -> SettingsMobilePickerSheet(
            title = stringResource(Res.string.settings_tab_background),
            selectedValue = state.backgroundStyle,
            options = BackgroundStyle.entries.map {
                SettingsMobilePickerOption(
                    it,
                    it.label(),
                    it.hint(),
                )
            },
            onDismiss = { dialogs.activePicker = null },
            onSelected = {
                onEvent(SettingsState.Event.BackgroundStyleSelected(it))
                dialogs.activePicker = null
            },
        )

        SettingsMobilePicker.NAV_TRANSITION -> SettingsMobilePickerSheet(
            title = stringResource(Res.string.settings_nav_transition_title),
            selectedValue = state.navTransitionStyle,
            options = NavTransitionStyle.entries.map {
                SettingsMobilePickerOption(
                    it,
                    it.label(),
                    it.hint(),
                )
            },
            onDismiss = { dialogs.activePicker = null },
            onSelected = {
                onEvent(SettingsState.Event.NavTransitionStyleSelected(it))
                dialogs.activePicker = null
            },
        )

        SettingsMobilePicker.MOBILE_NAVIGATION_BAR -> SettingsMobilePickerSheet(
            title = stringResource(Res.string.settings_mobile_navigation_bar_title),
            selectedValue = state.mobileNavigationBarStyle,
            options = MobileNavigationBarStyle.entries.map { SettingsMobilePickerOption(it, it.label()) },
            onDismiss = { dialogs.activePicker = null },
            onSelected = {
                onEvent(SettingsState.Event.MobileNavigationBarStyleSelected(it))
                dialogs.activePicker = null
            },
        )

        SettingsMobilePicker.TORRENT_SORT -> SettingsMobilePickerSheet(
            title = stringResource(Res.string.settings_torrent_sort_title),
            selectedValue = state.torrent.sort,
            options = TorrentSort.entries.map {
                SettingsMobilePickerOption(
                    it,
                    it.label(),
                    it.hint(),
                )
            },
            onDismiss = { dialogs.activePicker = null },
            onSelected = {
                onEvent(SettingsState.Event.TorrentSettingsChanged(state.torrent.copy(sort = it)))
                dialogs.activePicker = null
            },
        )

        SettingsMobilePicker.PLAYER_ORIENTATION -> SettingsMobilePickerSheet(
            title = stringResource(Res.string.settings_player_orientation_title),
            selectedValue = state.playerOrientationMode,
            options = PlayerOrientationMode.entries.map {
                SettingsMobilePickerOption(
                    it,
                    it.label(),
                    it.hint(),
                    icon = it.icon(),
                )
            },
            onDismiss = { dialogs.activePicker = null },
            onSelected = {
                onEvent(SettingsState.Event.PlayerOrientationModeSelected(it))
                dialogs.activePicker = null
            },
        )

        SettingsMobilePicker.SUBTITLE_COLOR -> SettingsMobilePickerSheet(
            title = stringResource(Res.string.settings_subtitle_color_title),
            selectedValue = state.subtitleStyle.textColor,
            options = PlayerSubtitleTextColor.entries.map {
                SettingsMobilePickerOption(
                    it,
                    it.label(),
                    labelColor = it.color,
                    icon = it.icon(),
                    iconColor = it.color,
                )
            },
            onDismiss = { dialogs.activePicker = null },
            onSelected = {
                onEvent(
                    SettingsState.Event.SubtitleStyleSelected(
                        state.subtitleStyle.copy(textColor = it),
                    ),
                )
                dialogs.activePicker = null
            },
        )

        SettingsMobilePicker.SUBTITLE_BACKGROUND -> SettingsMobilePickerSheet(
            title = stringResource(Res.string.settings_tab_background),
            selectedValue = state.subtitleStyle.background,
            options = PlayerSubtitleBackground.entries.map {
                SettingsMobilePickerOption(it, it.label(), icon = it.icon())
            },
            onDismiss = { dialogs.activePicker = null },
            onSelected = {
                onEvent(
                    SettingsState.Event.SubtitleStyleSelected(
                        state.subtitleStyle.copy(background = it),
                    ),
                )
                dialogs.activePicker = null
            },
        )

        SettingsMobilePicker.SUBTITLE_EDGE -> SettingsMobilePickerSheet(
            title = stringResource(Res.string.settings_subtitle_edge_title),
            selectedValue = state.subtitleStyle.edge,
            options = PlayerSubtitleEdge.entries.map {
                SettingsMobilePickerOption(it, it.label(), icon = it.icon())
            },
            onDismiss = { dialogs.activePicker = null },
            onSelected = {
                onEvent(
                    SettingsState.Event.SubtitleStyleSelected(
                        state.subtitleStyle.copy(edge = it),
                    ),
                )
                dialogs.activePicker = null
            },
        )

        SettingsMobilePicker.INTERFACE_LANGUAGE -> SettingsMobilePickerSheet(
            title = stringResource(Res.string.settings_interface_language_title),
            selectedValue = state.interfaceLanguage,
            options = AppInterfaceLanguage.entries.map {
                SettingsMobilePickerOption(it, it.label())
            },
            onDismiss = { dialogs.activePicker = null },
            onSelected = {
                onEvent(SettingsState.Event.InterfaceLanguageSelected(it))
                dialogs.activePicker = null
            },
        )

        SettingsMobilePicker.CONTENT_LANGUAGE -> SettingsMobilePickerSheet(
            title = stringResource(Res.string.settings_content_language_title),
            selectedValue = state.contentLanguage,
            options = YaniContentLanguage.entries.map {
                SettingsMobilePickerOption(
                    it,
                    it.label(),
                )
            },
            onDismiss = { dialogs.activePicker = null },
            onSelected = {
                onEvent(SettingsState.Event.ContentLanguageSelected(it))
                dialogs.activePicker = null
            },
        )

        null -> Unit
    }

    if (dialogs.showCacheStorage) {
        CacheStorageMobileDialog(
            entries = state.cacheStorageEntries,
            totalBytes = state.cacheStorageTotalBytes,
            isLoading = state.isCacheStorageLoading,
            onRefresh = { onEvent(SettingsState.Event.CacheStorageRefreshRequested) },
            onDismiss = { dialogs.showCacheStorage = false },
        )
    }

    if (state.isLogRecordingRestartConfirmVisible) {
        MobileLogRecordingConfirmationDialog(
            onConfirm = { onEvent(SettingsState.Event.AppLogRecordingEnableConfirmed) },
            onDismiss = { onEvent(SettingsState.Event.AppLogRecordingEnableDismissed) },
        )
    }

    if (state.isGuestDataClearConfirmVisible) {
        MobileClearGuestDataConfirmationDialog(
            onConfirm = { onEvent(SettingsState.Event.ClearGuestDataConfirmed) },
            onDismiss = { onEvent(SettingsState.Event.ClearGuestDataDismissed) },
        )
    }

    dialogs.pendingInterfaceMode?.let { targetMode ->
        MobileInterfaceModeConfirmationDialog(
            targetModeLabel = targetMode.label(),
            onConfirm = {
                dialogs.pendingInterfaceMode = null
                onEvent(SettingsState.Event.InterfaceModeSelected(targetMode))
            },
            onDismiss = { dialogs.pendingInterfaceMode = null },
        )
    }
}
