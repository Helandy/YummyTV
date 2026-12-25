package su.afk.yummy.tv.feature.settings.ui.mobile.view.category

import su.afk.yummy.tv.feature.settings.model.hint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.platform.rememberPlatformCopyToClipboard
import su.afk.yummy.tv.core.designsystem.platform.rememberPlatformOpenUrl
import su.afk.yummy.tv.core.designsystem.platform.rememberPlatformShowToast
import su.afk.yummy.tv.core.utils.system.BOOSTY_URL
import su.afk.yummy.tv.core.utils.system.COMMUNITY_TELEGRAM_HANDLE
import su.afk.yummy.tv.core.utils.system.COMMUNITY_TELEGRAM_URL
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.ui.mobile.SettingsBuildInfo
import su.afk.yummy.tv.feature.settings.ui.mobile.view.ReleaseNotesMobileSheet
import su.afk.yummy.tv.feature.settings.ui.mobile.view.SettingsMobileAboutRow
import su.afk.yummy.tv.feature.settings.ui.mobile.view.SettingsMobileSection
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_analytics_id_copied
import su.afk.yummy.tv.feature.settings.resources.settings_analytics_id_label
import su.afk.yummy.tv.feature.settings.resources.settings_boosty_label
import su.afk.yummy.tv.feature.settings.resources.settings_community_telegram_label
import su.afk.yummy.tv.feature.settings.resources.settings_feedback_label
import su.afk.yummy.tv.feature.settings.resources.settings_logs_hint
import su.afk.yummy.tv.feature.settings.resources.settings_logs_label
import su.afk.yummy.tv.feature.settings.resources.settings_release_notes_hint
import su.afk.yummy.tv.feature.settings.resources.settings_release_notes_label
import su.afk.yummy.tv.feature.settings.resources.settings_repository_url
import su.afk.yummy.tv.feature.settings.resources.settings_session_storage_fallback
import su.afk.yummy.tv.feature.settings.resources.settings_session_storage_label
import su.afk.yummy.tv.feature.settings.resources.settings_update_check
import su.afk.yummy.tv.feature.settings.resources.settings_version_label
@Composable
internal fun SettingsMobileAboutContent(
    state: SettingsState.State,
    onEvent: (SettingsState.Event) -> Unit,
) {
    val copyToClipboard = rememberPlatformCopyToClipboard()
    val showToast = rememberPlatformShowToast()
    val openExternalUri = rememberPlatformOpenUrl()
    val analyticsIdLabel = stringResource(Res.string.settings_analytics_id_label)
    val repositoryUrl = stringResource(Res.string.settings_repository_url)
    var showReleaseNotes by rememberSaveable { mutableStateOf(false) }

    SettingsMobileSection {
        SettingsMobileAboutRow(
            label = stringResource(Res.string.settings_release_notes_label),
            hint = stringResource(Res.string.settings_release_notes_hint),
            onClick = { showReleaseNotes = true },
        )
        SettingsMobileAboutRow(
            label = stringResource(Res.string.settings_version_label),
            hint = SettingsBuildInfo.VERSION_NAME,
        )
        SettingsMobileAboutRow(
            label = stringResource(Res.string.settings_update_check),
            hint = stringResource(state.updateCheck.hint),
            modifier = Modifier.testTag("settings_check_update"),
            onClick = { onEvent(SettingsState.Event.CheckUpdate) },
        )
        state.analyticsDeviceId?.let { deviceId ->
            val copiedText = stringResource(Res.string.settings_analytics_id_copied)
            SettingsMobileAboutRow(
                label = stringResource(Res.string.settings_analytics_id_label),
                hint = deviceId,
                onClick = {
                    copyToClipboard(deviceId.filterNot(Char::isWhitespace), analyticsIdLabel)
                    showToast(copiedText)
                },
            )
        }
        if (state.isFallbackSessionStorage) {
            SettingsMobileAboutRow(
                label = stringResource(Res.string.settings_session_storage_label),
                hint = stringResource(Res.string.settings_session_storage_fallback),
            )
        }
        // Логи пишутся только при включённой записи (Общие → «Запись логов»).
        if (state.appLogRecordingEnabled) {
            SettingsMobileAboutRow(
                label = stringResource(Res.string.settings_logs_label),
                hint = stringResource(Res.string.settings_logs_hint),
                onClick = { onEvent(SettingsState.Event.ShareLogsClicked) },
            )
        }
        SettingsMobileAboutRow(
            label = stringResource(Res.string.settings_feedback_label),
            hint = repositoryUrl,
            onClick = { openExternalUri(repositoryUrl) },
        )
        SettingsMobileAboutRow(
            label = stringResource(Res.string.settings_community_telegram_label),
            hint = COMMUNITY_TELEGRAM_HANDLE,
            onClick = { openExternalUri(COMMUNITY_TELEGRAM_URL) },
        )
        SettingsMobileAboutRow(
            label = stringResource(Res.string.settings_boosty_label),
            hint = BOOSTY_URL.removePrefix("https://"),
            onClick = { openExternalUri(BOOSTY_URL) },
        )
    }

    if (showReleaseNotes) {
        LaunchedEffect(Unit) { onEvent(SettingsState.Event.ReleaseNotesRequested) }
        ReleaseNotesMobileSheet(
            status = state.releaseNotes,
            onRetry = { onEvent(SettingsState.Event.ReleaseNotesRequested) },
            onMore = { onEvent(SettingsState.Event.MoreReleaseNotesRequested) },
            onDismiss = { showReleaseNotes = false },
        )
    }
}
