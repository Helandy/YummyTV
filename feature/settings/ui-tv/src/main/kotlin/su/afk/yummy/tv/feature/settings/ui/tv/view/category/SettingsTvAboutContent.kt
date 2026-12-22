package su.afk.yummy.tv.feature.settings.ui.tv.view.category

import su.afk.yummy.tv.feature.settings.model.hint
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.utils.system.BOOSTY_URL
import su.afk.yummy.tv.core.utils.system.COMMUNITY_TELEGRAM_HANDLE
import su.afk.yummy.tv.core.utils.system.COMMUNITY_TELEGRAM_URL
import su.afk.yummy.tv.core.utils.system.copyToClipboard
import su.afk.yummy.tv.core.utils.system.openExternalUri
import su.afk.yummy.tv.feature.settings.ui.tv.BuildConfig
import su.afk.yummy.tv.feature.settings.SettingsState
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
import su.afk.yummy.tv.feature.settings.ui.tv.utils.restoreCategoryFocusOnLeft
import su.afk.yummy.tv.feature.settings.ui.tv.view.AboutRow
import su.afk.yummy.tv.feature.settings.ui.tv.view.ReleaseNotesTvDialog
import su.afk.yummy.tv.feature.settings.ui.tv.view.SettingsDivider
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.hint
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.label

@Composable
internal fun SettingsTvAboutContent(
    state: SettingsState.State,
    tabFocusRequester: FocusRequester,
    tabContentFocusRequester: FocusRequester,
    onEvent: (SettingsState.Event) -> Unit,
) {
    val repositoryUrl = stringResource(Res.string.settings_repository_url)
    val context = LocalContext.current
    val analyticsIdLabel = stringResource(Res.string.settings_analytics_id_label)
    var showReleaseNotes by rememberSaveable { mutableStateOf(false) }

    AboutRow(
        label = stringResource(Res.string.settings_release_notes_label),
        hint = stringResource(Res.string.settings_release_notes_hint),
        modifier = Modifier
            .focusRequester(tabContentFocusRequester)
            .restoreCategoryFocusOnLeft(tabFocusRequester),
        onClick = { showReleaseNotes = true },
    )
    SettingsDivider()
    AboutRow(
        label = stringResource(Res.string.settings_version_label),
        hint = BuildConfig.VERSION_NAME,
        modifier = Modifier.restoreCategoryFocusOnLeft(tabFocusRequester),
    )
    SettingsDivider()
    AboutRow(
        label = stringResource(Res.string.settings_update_check),
        hint = stringResource(state.updateCheck.hint),
        modifier = Modifier.testTag("settings_check_update").restoreCategoryFocusOnLeft(tabFocusRequester),
        onClick = { onEvent(SettingsState.Event.CheckUpdate) },
    )
    state.analyticsDeviceId?.let { deviceId ->
        val copiedText = stringResource(Res.string.settings_analytics_id_copied)
        SettingsDivider()
        AboutRow(
            label = stringResource(Res.string.settings_analytics_id_label),
            hint = deviceId,
            modifier = Modifier.restoreCategoryFocusOnLeft(tabFocusRequester),
            onClick = {
                if (context.copyToClipboard(analyticsIdLabel, deviceId.filterNot(Char::isWhitespace))) {
                    Toast.makeText(context, copiedText, Toast.LENGTH_SHORT).show()
                }
            },
        )
    }
    if (state.isFallbackSessionStorage) {
        SettingsDivider()
        AboutRow(
            label = stringResource(Res.string.settings_session_storage_label),
            hint = stringResource(Res.string.settings_session_storage_fallback),
            modifier = Modifier.restoreCategoryFocusOnLeft(tabFocusRequester),
        )
    }
    // Логи пишутся только при включённой записи (Общие → «Запись логов»).
    if (state.appLogRecordingEnabled) {
        SettingsDivider()
        AboutRow(
            label = stringResource(Res.string.settings_logs_label),
            hint = stringResource(Res.string.settings_logs_hint),
            modifier = Modifier.restoreCategoryFocusOnLeft(tabFocusRequester),
            onClick = { onEvent(SettingsState.Event.ShareLogsClicked) },
        )
    }
    SettingsDivider()
    AboutRow(
        label = stringResource(Res.string.settings_feedback_label),
        hint = repositoryUrl,
        modifier = Modifier.restoreCategoryFocusOnLeft(tabFocusRequester),
        onClick = { context.openExternalUri(repositoryUrl) },
    )
    SettingsDivider()
    AboutRow(
        label = stringResource(Res.string.settings_community_telegram_label),
        hint = COMMUNITY_TELEGRAM_HANDLE,
        modifier = Modifier.restoreCategoryFocusOnLeft(tabFocusRequester),
        onClick = { context.openExternalUri(COMMUNITY_TELEGRAM_URL) },
    )
    SettingsDivider()
    AboutRow(
        label = stringResource(Res.string.settings_boosty_label),
        hint = BOOSTY_URL.removePrefix("https://"),
        modifier = Modifier.restoreCategoryFocusOnLeft(tabFocusRequester),
        onClick = { context.openExternalUri(BOOSTY_URL) },
    )

    if (showReleaseNotes) {
        LaunchedEffect(Unit) { onEvent(SettingsState.Event.ReleaseNotesRequested) }
        ReleaseNotesTvDialog(
            status = state.releaseNotes,
            onRetry = { onEvent(SettingsState.Event.ReleaseNotesRequested) },
            onMore = { onEvent(SettingsState.Event.MoreReleaseNotesRequested) },
            onDismiss = { showReleaseNotes = false },
        )
    }
}
