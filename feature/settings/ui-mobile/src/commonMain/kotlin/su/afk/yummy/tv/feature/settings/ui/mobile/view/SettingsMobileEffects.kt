package su.afk.yummy.tv.feature.settings.ui.mobile.view

import androidx.compose.runtime.Composable
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.getString
import su.afk.yummy.tv.core.designsystem.mvi.collectAsEffect
import su.afk.yummy.tv.core.designsystem.platform.rememberOpenDocumentTreePicker
import su.afk.yummy.tv.core.designsystem.platform.rememberPlatformShowToast
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_clear_cache_done
import su.afk.yummy.tv.feature.settings.resources.settings_clear_cache_failed
import su.afk.yummy.tv.feature.settings.resources.settings_clear_guest_data_done
import su.afk.yummy.tv.feature.settings.resources.settings_clear_guest_data_empty
import su.afk.yummy.tv.feature.settings.resources.settings_clear_guest_data_failed
import su.afk.yummy.tv.feature.settings.resources.settings_interface_restart_failed
import su.afk.yummy.tv.feature.settings.resources.settings_log_recording_restart_failed
import su.afk.yummy.tv.feature.settings.resources.settings_logs_failed
import su.afk.yummy.tv.feature.settings.resources.settings_logs_saved
import su.afk.yummy.tv.feature.settings.resources.settings_video_export_directory_error
import su.afk.yummy.tv.feature.settings.ui.mobile.utils.rememberPlatformColdRestartApplication
import su.afk.yummy.tv.feature.settings.ui.mobile.utils.rememberPlatformRestartApplication
import su.afk.yummy.tv.feature.settings.ui.mobile.utils.rememberPlatformShareLogs

/** Обработка одноразовых эффектов настроек: рестарт после смены интерфейса и выбор папки экспорта. */
@Composable
internal fun SettingsMobileEffects(
    effect: Flow<SettingsState.Effect>,
    onEvent: (SettingsState.Event) -> Unit,
) {
    val showToast = rememberPlatformShowToast()
    val restartApplication = rememberPlatformRestartApplication()
    val coldRestartApplication = rememberPlatformColdRestartApplication()
    val shareLogs = rememberPlatformShareLogs(
        onFallbackSave = { onEvent(SettingsState.Event.SaveLogsClicked) },
    )
    val openDocumentTree = rememberOpenDocumentTreePicker { uri ->
        uri?.let { onEvent(SettingsState.Event.VideoExportDirectoryGranted(it)) }
    }

    effect.collectAsEffect { settingsEffect ->
        when (settingsEffect) {
            SettingsState.Effect.RestartApplication -> {
                if (!restartApplication()) {
                    showToast(getString(Res.string.settings_interface_restart_failed))
                }
            }

            SettingsState.Effect.ColdRestartApplication -> {
                if (!coldRestartApplication()) {
                    showToast(getString(Res.string.settings_log_recording_restart_failed))
                }
            }

            SettingsState.Effect.OpenVideoExportDirectoryPicker ->
                openDocumentTree()

            is SettingsState.Effect.ShareLogs ->
                shareLogs(settingsEffect.uri)

            is SettingsState.Effect.LogsSaved ->
                showToast(getString(Res.string.settings_logs_saved, settingsEffect.path))

            SettingsState.Effect.LogsFailed ->
                showToast(getString(Res.string.settings_logs_failed))

            SettingsState.Effect.CacheCleared ->
                showToast(getString(Res.string.settings_clear_cache_done))

            SettingsState.Effect.CacheClearFailed ->
                showToast(getString(Res.string.settings_clear_cache_failed))

            SettingsState.Effect.GuestDataCleared ->
                showToast(getString(Res.string.settings_clear_guest_data_done))

            SettingsState.Effect.GuestDataAlreadyEmpty ->
                showToast(getString(Res.string.settings_clear_guest_data_empty))

            SettingsState.Effect.GuestDataClearFailed ->
                showToast(getString(Res.string.settings_clear_guest_data_failed))

            SettingsState.Effect.VideoExportDirectorySelectionFailed ->
                showToast(getString(Res.string.settings_video_export_directory_error))
        }
    }
}
