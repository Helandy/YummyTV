package su.afk.yummy.tv.feature.settings.ui.desktop.view.preferences

import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopFileDialog
import su.afk.yummy.tv.core.designsystem.desktop.action_logs
import su.afk.yummy.tv.core.designsystem.desktop.action_record
import su.afk.yummy.tv.core.designsystem.desktop.auto_folder
import su.afk.yummy.tv.core.designsystem.desktop.batch_best
import su.afk.yummy.tv.core.designsystem.desktop.contsize
import su.afk.yummy.tv.core.designsystem.desktop.desktop_cancel
import su.afk.yummy.tv.core.designsystem.desktop.episode_labels
import su.afk.yummy.tv.core.designsystem.desktop.episode_notices
import su.afk.yummy.tv.core.designsystem.desktop.lang_content
import su.afk.yummy.tv.core.designsystem.desktop.layout_title
import su.afk.yummy.tv.core.designsystem.desktop.row_layout
import su.afk.yummy.tv.core.designsystem.desktop.season_choice
import su.afk.yummy.tv.core.designsystem.desktop.settings_success
import su.afk.yummy.tv.core.designsystem.desktop.share_logs
import su.afk.yummy.tv.core.designsystem.desktop.stats_cache
import su.afk.yummy.tv.core.designsystem.desktop.tiles_layout
import su.afk.yummy.tv.core.designsystem.desktop.wifi_download
import su.afk.yummy.tv.core.model.seasonal.SeasonalTheme
import su.afk.yummy.tv.core.model.settings.LibraryContinueWatchingCardSize
import su.afk.yummy.tv.core.model.settings.NewEpisodesSource
import su.afk.yummy.tv.core.model.settings.TitleCardLayout
import su.afk.yummy.tv.core.model.settings.YaniContentLanguage
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_auto_manage_library_lists_label
import su.afk.yummy.tv.feature.settings.resources.settings_beta_updates_label
import su.afk.yummy.tv.feature.settings.resources.settings_clear_cache_done
import su.afk.yummy.tv.feature.settings.resources.settings_clear_cache_failed
import su.afk.yummy.tv.feature.settings.resources.settings_clear_cache_title
import su.afk.yummy.tv.feature.settings.resources.settings_clear_guest_data_confirm
import su.afk.yummy.tv.feature.settings.resources.settings_clear_guest_data_confirm_message
import su.afk.yummy.tv.feature.settings.resources.settings_clear_guest_data_confirm_title
import su.afk.yummy.tv.feature.settings.resources.settings_clear_guest_data_title
import su.afk.yummy.tv.feature.settings.resources.settings_episode_push_label
import su.afk.yummy.tv.feature.settings.resources.settings_guest_transfer_title
import su.afk.yummy.tv.feature.settings.resources.settings_library_episode_push_label
import su.afk.yummy.tv.feature.settings.resources.settings_library_tab_completed
import su.afk.yummy.tv.feature.settings.resources.settings_library_tab_dropped
import su.afk.yummy.tv.feature.settings.resources.settings_library_tab_favorites
import su.afk.yummy.tv.feature.settings.resources.settings_library_tab_planned
import su.afk.yummy.tv.feature.settings.resources.settings_library_tab_postponed
import su.afk.yummy.tv.feature.settings.resources.settings_library_tab_watching
import su.afk.yummy.tv.feature.settings.resources.settings_list_transfer_title
import su.afk.yummy.tv.feature.settings.resources.settings_logs_failed
import su.afk.yummy.tv.feature.settings.resources.settings_minimal_details
import su.afk.yummy.tv.feature.settings.resources.settings_mobile_login_on_tv
import su.afk.yummy.tv.feature.settings.resources.settings_new_episodes_sources_title
import su.afk.yummy.tv.feature.settings.resources.settings_onboarding_reset
import su.afk.yummy.tv.feature.settings.resources.settings_onboarding_reset_done
import su.afk.yummy.tv.feature.settings.resources.settings_save_last_search_label
import su.afk.yummy.tv.feature.settings.resources.settings_seasonal_decorations
import su.afk.yummy.tv.feature.settings.resources.settings_show_catalog_title_year
import su.afk.yummy.tv.feature.settings.resources.settings_show_library_title_year
import su.afk.yummy.tv.feature.settings.resources.settings_video_export_auto_label
import su.afk.yummy.tv.feature.settings.ui.desktop.view.PreferenceSwitch
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes

@Composable
internal fun DesktopGeneralPreferences(
    state: SettingsState.State,
    onMessage: (StringResource) -> Unit,
    onEvent: (SettingsState.Event) -> Unit,
) {
    TextButton(
        onClick = { onEvent(SettingsState.Event.LoginOnTvSelected) },
        modifier = Modifier.testTag("settingsLoginTv"),
    ) { Text(stringResource(Res.string.settings_mobile_login_on_tv)) }
    Text(stringResource(DesktopRes.string.lang_content))
    Row {
        YaniContentLanguage.entries.forEach { choice ->
            FilterChip(
                selected = state.contentLanguage == choice,
                onClick = { onEvent(SettingsState.Event.ContentLanguageSelected(choice)) },
                label = { Text(choice.apiCode) },
                modifier = Modifier.testTag("content_$choice"),
            )
        }
    }
    PreferenceSwitch("rememberSearch", Res.string.settings_save_last_search_label, state.saveLastSearchEnabled) {
        onEvent(SettingsState.Event.SaveLastSearchToggled)
    }
    PreferenceSwitch("autoLists", Res.string.settings_auto_manage_library_lists_label, state.autoManageLibraryLists) {
        onEvent(SettingsState.Event.AutoManageLibraryListsToggled)
    }
    OutlinedButton(
        onClick = {
            onEvent(SettingsState.Event.OnboardingReset)
            onMessage(Res.string.settings_onboarding_reset_done)
        },
        modifier = Modifier.testTag("resetHints"),
    ) { Text(stringResource(Res.string.settings_onboarding_reset)) }
}

@Composable
internal fun DesktopAppearancePreferences(
    state: SettingsState.State,
    onEvent: (SettingsState.Event) -> Unit,
) {
    Text(stringResource(DesktopRes.string.layout_title))
    Row {
        TitleCardLayout.entries.forEach { choice ->
            FilterChip(
                selected = state.titleCardLayout == choice,
                onClick = { onEvent(SettingsState.Event.TitleCardLayoutSelected(choice)) },
                label = {
                    Text(
                        stringResource(
                            if (choice == TitleCardLayout.ROW) {
                                DesktopRes.string.row_layout
                            } else {
                                DesktopRes.string.tiles_layout
                            },
                        ),
                    )
                },
                modifier = Modifier.testTag("layout_$choice"),
            )
        }
    }
    Text(stringResource(DesktopRes.string.contsize))
    Row {
        LibraryContinueWatchingCardSize.entries.forEach { choice ->
            FilterChip(
                selected = state.libraryContinueWatchingCardSize == choice,
                onClick = { onEvent(SettingsState.Event.LibraryContinueWatchingCardSizeSelected(choice)) },
                label = { Text(choice.name) },
                modifier = Modifier.testTag("size_$choice"),
            )
        }
    }
    Text(stringResource(DesktopRes.string.season_choice))
    FlowRow {
        (listOf<SeasonalTheme?>(null) + SeasonalTheme.entries).forEach { choice ->
            FilterChip(
                selected = state.seasonalThemeOverride == choice,
                onClick = { onEvent(SettingsState.Event.SeasonalThemeSelected(choice)) },
                label = { Text(choice?.name ?: stringResource(DesktopRes.string.batch_best)) },
                modifier = Modifier.testTag("season_$choice"),
            )
        }
    }
    PreferenceSwitch("flags", DesktopRes.string.episode_labels, state.showEpisodeFlags) {
        onEvent(SettingsState.Event.ShowEpisodeFlagsToggled)
    }
    PreferenceSwitch("catalogYear", Res.string.settings_show_catalog_title_year, state.showCatalogTitleYear) {
        onEvent(SettingsState.Event.ShowCatalogTitleYearToggled)
    }
    PreferenceSwitch("libraryYear", Res.string.settings_show_library_title_year, state.showLibraryTitleYear) {
        onEvent(SettingsState.Event.ShowLibraryTitleYearToggled)
    }
    PreferenceSwitch("minimalDetails", Res.string.settings_minimal_details, state.minimalDetails) {
        onEvent(SettingsState.Event.MinimalDetailsToggled)
    }
    PreferenceSwitch("seasonal", Res.string.settings_seasonal_decorations, state.seasonalDecorationsEnabled) {
        onEvent(SettingsState.Event.SeasonalDecorationsToggled)
    }
}

@Composable
internal fun DesktopStoragePreferences(
    state: SettingsState.State,
    scope: CoroutineScope,
    cacheSize: suspend () -> String,
    clearCaches: suspend () -> Unit,
    onMessage: (StringResource) -> Unit,
    onEvent: (SettingsState.Event) -> Unit,
) {
    TextButton(
        onClick = { onEvent(SettingsState.Event.ListTransferSelected) },
        modifier = Modifier.testTag("settingsTransfer"),
    ) { Text(stringResource(Res.string.settings_list_transfer_title)) }
    if (state.isYaniSignedIn) {
        TextButton(
            onClick = { onEvent(SettingsState.Event.GuestLibraryTransferSelected) },
            modifier = Modifier.testTag("settingsGuestTransfer"),
        ) { Text(stringResource(Res.string.settings_guest_transfer_title)) }
        TextButton(
            onClick = { onEvent(SettingsState.Event.ClearGuestDataRequested) },
            modifier = Modifier.testTag("settingsClearGuestData"),
        ) { Text(stringResource(Res.string.settings_clear_guest_data_title)) }
    }
    if (state.isGuestDataClearConfirmVisible) {
        AlertDialog(
            onDismissRequest = { onEvent(SettingsState.Event.ClearGuestDataDismissed) },
            title = { Text(stringResource(Res.string.settings_clear_guest_data_confirm_title)) },
            text = { Text(stringResource(Res.string.settings_clear_guest_data_confirm_message)) },
            confirmButton = {
                TextButton(onClick = { onEvent(SettingsState.Event.ClearGuestDataConfirmed) }) {
                    Text(stringResource(Res.string.settings_clear_guest_data_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { onEvent(SettingsState.Event.ClearGuestDataDismissed) }) {
                    Text(stringResource(DesktopRes.string.desktop_cancel))
                }
            },
        )
    }
    var usage by remember { mutableStateOf("") }
    TextButton(onClick = { scope.launch { usage = cacheSize() } }, modifier = Modifier.testTag("cacheUsage")) {
        Text(stringResource(DesktopRes.string.stats_cache) + " " + usage)
    }
    PreferenceSwitch("wifiOnly", DesktopRes.string.wifi_download, state.videoDownloadWifiOnly) {
        onEvent(SettingsState.Event.VideoDownloadWifiOnlyToggled)
    }
    val exportFolder = state.videoExportDirectoryName.orEmpty()
    OutlinedButton(
        onClick = {
            DesktopFileDialog.pickDirectory(exportFolder.ifBlank { System.getProperty("user.home") })?.let { path ->
                onEvent(SettingsState.Event.VideoExportDirectoryGranted(path))
            }
        },
        modifier = Modifier.testTag("pickExportFolder"),
    ) { Text(stringResource(DesktopRes.string.auto_folder) + " " + exportFolder) }
    if (exportFolder.isNotBlank()) {
        PreferenceSwitch("autoExport", Res.string.settings_video_export_auto_label, state.videoExportAutoEnabled) {
            onEvent(SettingsState.Event.VideoExportAutoToggled)
        }
    }
    OutlinedButton(
        onClick = {
            scope.launch {
                onMessage(
                    runCatching {
                        clearCaches()
                        Res.string.settings_clear_cache_done
                    }.getOrDefault(Res.string.settings_clear_cache_failed),
                )
            }
        },
        modifier = Modifier.testTag("clearCaches"),
    ) { Text(stringResource(Res.string.settings_clear_cache_title)) }
}

@Composable
internal fun DesktopAboutPreferences(
    state: SettingsState.State,
    scope: CoroutineScope,
    shareDiagnostics: suspend () -> Unit,
    saveLog: suspend (String) -> Unit,
    onMessage: (StringResource) -> Unit,
    onEvent: (SettingsState.Event) -> Unit,
) {
    TextButton(
        onClick = {
            scope.launch {
                onMessage(
                    runCatching {
                        shareDiagnostics()
                        DesktopRes.string.settings_success
                    }.getOrDefault(Res.string.settings_logs_failed),
                )
            }
        },
        modifier = Modifier.testTag("shareDiagnostics"),
    ) { Text(stringResource(DesktopRes.string.share_logs)) }
    PreferenceSwitch("betaReleases", Res.string.settings_beta_updates_label, state.betaUpdatesEnabled) {
        onEvent(SettingsState.Event.BetaUpdatesToggled)
    }
    PreferenceSwitch("sectionLog", DesktopRes.string.action_record, state.appLogRecordingEnabled) { enabled ->
        if (enabled) {
            onEvent(SettingsState.Event.AppLogRecordingEnableConfirmed)
        } else {
            onEvent(SettingsState.Event.AppLogRecordingToggled)
        }
    }
    val logLabel = stringResource(DesktopRes.string.action_logs)
    OutlinedButton(
        onClick = {
            DesktopFileDialog.pickSaveFileUri(logLabel, "YummyTV.log")?.let { uri ->
                scope.launch {
                    onMessage(
                        runCatching {
                            saveLog(uri)
                            DesktopRes.string.settings_success
                        }.getOrDefault(Res.string.settings_logs_failed),
                    )
                }
            }
        },
        modifier = Modifier.testTag("saveSectionLog"),
    ) { Text(logLabel) }
}

@Composable
internal fun DesktopNotificationsPreferences(
    state: SettingsState.State,
    onEvent: (SettingsState.Event) -> Unit,
) {
    Text(stringResource(DesktopRes.string.episode_notices))
    PreferenceSwitch("episodeNotices", Res.string.settings_episode_push_label, state.episodePushEnabled) {
        onEvent(SettingsState.Event.EpisodePushToggled(it))
    }
    PreferenceSwitch(
        "libraryNotices",
        Res.string.settings_library_episode_push_label,
        state.libraryEpisodePushEnabled,
    ) {
        onEvent(SettingsState.Event.LibraryEpisodePushToggled(it))
    }
    Text(stringResource(Res.string.settings_new_episodes_sources_title))
    FlowRow {
        NewEpisodesSource.entries.forEach { source ->
            val label = when (source) {
                NewEpisodesSource.WATCHING -> Res.string.settings_library_tab_watching
                NewEpisodesSource.PLANNED -> Res.string.settings_library_tab_planned
                NewEpisodesSource.COMPLETED -> Res.string.settings_library_tab_completed
                NewEpisodesSource.POSTPONED -> Res.string.settings_library_tab_postponed
                NewEpisodesSource.DROPPED -> Res.string.settings_library_tab_dropped
                NewEpisodesSource.FAVORITES -> Res.string.settings_library_tab_favorites
            }
            FilterChip(
                selected = source in state.newEpisodesSources,
                onClick = { onEvent(SettingsState.Event.NewEpisodesSourceToggled(source)) },
                modifier = Modifier.testTag("newEpisodes_${source.name}"),
                label = { Text(stringResource(label)) },
            )
        }
    }
}
