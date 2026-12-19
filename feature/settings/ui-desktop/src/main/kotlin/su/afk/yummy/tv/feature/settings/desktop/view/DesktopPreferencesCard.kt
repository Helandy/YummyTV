package su.afk.yummy.tv.feature.settings.desktop.view

import su.afk.yummy.tv.core.model.settings.*
import su.afk.yummy.tv.core.model.seasonal.SeasonalTheme

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.*
import su.afk.yummy.tv.core.designsystem.desktop.DesktopFileDialog
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes
import su.afk.yummy.tv.core.model.settings.NewEpisodesSource
import su.afk.yummy.tv.feature.settings.DesktopPreferencesViewModel
import su.afk.yummy.tv.feature.settings.resources.*
import su.afk.yummy.tv.feature.settings.resources.Res

@Composable
internal fun DesktopPreferencesCard(
    settings: DesktopPreferencesViewModel,
    cacheSize: suspend () -> String,
    shareDiagnostics: suspend () -> Unit,
    clearCaches: suspend () -> Unit,
    saveLog: suspend (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<StringResource?>(null) }
    val sources by settings.newEpisodesSources.collectAsState(NewEpisodesSource.DEFAULT)
    SettingsCard(title = stringResource(DesktopRes.string.settings_app)) {
        val lang by settings.language.collectAsState(YaniContentLanguage.DEFAULT)
        val layout by settings.layout.collectAsState(TitleCardLayout.TILE)
        val size by settings.size.collectAsState(LibraryContinueWatchingCardSize.STANDARD)
        val season by settings.season.collectAsState(null)
        Text(stringResource(DesktopRes.string.lang_content))
        Row { YaniContentLanguage.entries.forEach { choice ->
            FilterChip(lang == choice, { scope.launch { settings.language(choice) } }, { Text(choice.apiCode) }, modifier = Modifier.testTag("content_$choice"))
        } }
        Text(stringResource(DesktopRes.string.layout_title))
        Row { TitleCardLayout.entries.forEach { choice ->
            FilterChip(layout == choice, { scope.launch { settings.layout(choice) } },
                { Text(stringResource(if (choice == TitleCardLayout.ROW) DesktopRes.string.row_layout else DesktopRes.string.tiles_layout)) },
                modifier = Modifier.testTag("layout_$choice"))
        } }
        Text(stringResource(DesktopRes.string.contsize))
        Row { LibraryContinueWatchingCardSize.entries.forEach { choice ->
            FilterChip(size == choice, { scope.launch { settings.size(choice) } }, { Text(choice.name) }, modifier = Modifier.testTag("size_$choice"))
        } }
        Text(stringResource(DesktopRes.string.season_choice))
        FlowRow { (listOf<SeasonalTheme?>(null) + SeasonalTheme.entries).forEach { choice ->
            FilterChip(season == choice, { scope.launch { settings.season(choice) } },
                { Text(choice?.name ?: stringResource(DesktopRes.string.batch_best)) }, modifier = Modifier.testTag("season_$choice"))
        } }
        PreferenceSwitch("flags", DesktopRes.string.episode_labels, settings.flags, settings::flags)
        var usage by remember { mutableStateOf("") }
        TextButton(onClick = { scope.launch { usage = cacheSize() } }, modifier = Modifier.testTag("cacheUsage")) {
            Text(stringResource(DesktopRes.string.stats_cache) + " " + usage)
        }
        TextButton(onClick = { scope.launch {
            message = runCatching { shareDiagnostics(); DesktopRes.string.settings_success }.getOrDefault(Res.string.settings_logs_failed)
        } }, modifier = Modifier.testTag("shareDiagnostics")) { Text(stringResource(DesktopRes.string.share_logs)) }
        PreferenceSwitch("wifiOnly", DesktopRes.string.wifi_download, settings.videoDownloadWifiOnly, settings::setVideoDownloadWifiOnly)
        PreferenceSwitch("catalogYear", Res.string.settings_show_catalog_title_year, settings.showCatalogTitleYear, settings::setShowCatalogTitleYear)
        PreferenceSwitch("libraryYear", Res.string.settings_show_library_title_year, settings.showLibraryTitleYear, settings::setShowLibraryTitleYear)
        PreferenceSwitch("minimalDetails", Res.string.settings_minimal_details, settings.minimalDetails, settings::setMinimalDetails)
        PreferenceSwitch("rememberSearch", Res.string.settings_save_last_search_label, settings.saveLastSearchEnabled, settings::setSaveLastSearchEnabled)
        PreferenceSwitch("seasonal", Res.string.settings_seasonal_decorations, settings.seasonalDecorationsEnabled, settings::setSeasonalDecorationsEnabled)
        PreferenceSwitch("autoLists", Res.string.settings_auto_manage_library_lists_label, settings.autoManageLibraryLists, settings::setAutoManageLibraryLists)
        PreferenceSwitch("betaReleases", Res.string.settings_beta_updates_label, settings.betaUpdatesEnabled, settings::setBetaUpdatesEnabled)
        Text(stringResource(DesktopRes.string.episode_notices))
        PreferenceSwitch("episodeNotices", Res.string.settings_episode_push_label, settings.enabled, settings::setEnabled)
        PreferenceSwitch("libraryNotices", Res.string.settings_library_episode_push_label, settings.libraryEnabled, settings::setLibraryEnabled)
        val exportFolder by settings.videoExportDirectoryName.collectAsState("")
        OutlinedButton(onClick = {
            DesktopFileDialog.pickDirectory(exportFolder.ifBlank { System.getProperty("user.home") })?.let { path ->
                scope.launch { settings.setVideoExportDirectory(path) }
            }
        }, modifier = Modifier.testTag("pickExportFolder")) {
            Text(stringResource(DesktopRes.string.auto_folder) + " " + exportFolder)
        }
        if (exportFolder.isNotBlank()) {
            PreferenceSwitch("autoExport", Res.string.settings_video_export_auto_label, settings.videoExportAutoEnabled, settings::setVideoExportAutoEnabled)
        }
        PreferenceSwitch("sectionLog", DesktopRes.string.action_record, settings.appLogRecordingEnabled, settings::setAppLogRecordingEnabled)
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
                    selected = source in sources,
                    onClick = { scope.launch { settings.toggleSource(source) } },
                    modifier = Modifier.testTag("newEpisodes_${source.name}"),
                    label = { Text(stringResource(label)) },
                )
            }
        }
        OutlinedButton(onClick = {
            scope.launch {
                message = runCatching { clearCaches(); Res.string.settings_clear_cache_done }.getOrDefault(Res.string.settings_clear_cache_failed)
            }
        }, modifier = Modifier.testTag("clearCaches")) { Text(stringResource(Res.string.settings_clear_cache_title)) }
        val logLabel = stringResource(DesktopRes.string.action_logs)
        OutlinedButton(onClick = {
            DesktopFileDialog.pickSaveFileUri(logLabel, "YummyTV.log")?.let { uri ->
                scope.launch { message = runCatching { saveLog(uri); DesktopRes.string.settings_success }.getOrDefault(Res.string.settings_logs_failed) }
            }
        }, modifier = Modifier.testTag("saveSectionLog")) { Text(logLabel) }
        OutlinedButton(onClick = {
            scope.launch { settings.resetOnboarding(); message = Res.string.settings_onboarding_reset_done }
        }, modifier = Modifier.testTag("resetHints")) { Text(stringResource(Res.string.settings_onboarding_reset)) }
        ServerAddressField(settings)
        message?.let { Text(stringResource(it)) }
    }
}

@Composable
private fun PreferenceSwitch(tag: String, label: StringResource, flow: Flow<Boolean>, save: suspend (Boolean) -> Unit) {
    val value by flow.collectAsState(null)
    val scope = rememberCoroutineScope()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(label), modifier = Modifier.weight(1f))
        Switch(checked = value == true, enabled = value != null, onCheckedChange = { scope.launch { save(it) } }, modifier = Modifier.testTag(tag))
    }
}
