package su.afk.yummy.tv.feature.settings.view.category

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
import androidx.compose.ui.res.stringResource
import su.afk.yummy.tv.core.utils.system.BOOSTY_URL
import su.afk.yummy.tv.core.utils.system.COMMUNITY_TELEGRAM_HANDLE
import su.afk.yummy.tv.core.utils.system.COMMUNITY_TELEGRAM_URL
import su.afk.yummy.tv.core.utils.system.copyToClipboard
import su.afk.yummy.tv.core.utils.system.openExternalUri
import su.afk.yummy.tv.feature.settings.BuildConfig
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.presentation.R
import su.afk.yummy.tv.feature.settings.utils.restoreCategoryFocusOnLeft
import su.afk.yummy.tv.feature.settings.view.AboutRow
import su.afk.yummy.tv.feature.settings.view.ReleaseNotesTvDialog
import su.afk.yummy.tv.feature.settings.view.SettingsDivider
import su.afk.yummy.tv.feature.settings.common.utils.hint
import su.afk.yummy.tv.feature.settings.common.utils.label

@Composable
internal fun SettingsTvAboutContent(
    state: SettingsState.State,
    tabFocusRequester: FocusRequester,
    tabContentFocusRequester: FocusRequester,
    onEvent: (SettingsState.Event) -> Unit,
) {
    val repositoryUrl = stringResource(R.string.settings_repository_url)
    val context = LocalContext.current
    val analyticsIdLabel = stringResource(R.string.settings_analytics_id_label)
    var showReleaseNotes by rememberSaveable { mutableStateOf(false) }

    AboutRow(
        label = stringResource(R.string.settings_release_notes_label),
        hint = stringResource(R.string.settings_release_notes_hint),
        modifier = Modifier
            .focusRequester(tabContentFocusRequester)
            .restoreCategoryFocusOnLeft(tabFocusRequester),
        onClick = { showReleaseNotes = true },
    )
    SettingsDivider()
    AboutRow(
        label = stringResource(R.string.settings_version_label),
        hint = BuildConfig.VERSION_NAME,
        modifier = Modifier.restoreCategoryFocusOnLeft(tabFocusRequester),
    )
    SettingsDivider()
    AboutRow(
        label = stringResource(R.string.settings_update_check),
        hint = stringResource(state.updateCheck.hint),
        modifier = Modifier.testTag("settings_check_update").restoreCategoryFocusOnLeft(tabFocusRequester),
        onClick = { onEvent(SettingsState.Event.CheckUpdate) },
    )
    state.analyticsDeviceId?.let { deviceId ->
        SettingsDivider()
        AboutRow(
            label = stringResource(R.string.settings_analytics_id_label),
            hint = deviceId,
            modifier = Modifier.restoreCategoryFocusOnLeft(tabFocusRequester),
            onClick = {
                if (context.copyToClipboard(analyticsIdLabel, deviceId.filterNot(Char::isWhitespace))) {
                    Toast.makeText(context, R.string.settings_analytics_id_copied, Toast.LENGTH_SHORT).show()
                }
            },
        )
    }
    if (state.isFallbackSessionStorage) {
        SettingsDivider()
        AboutRow(
            label = stringResource(R.string.settings_session_storage_label),
            hint = stringResource(R.string.settings_session_storage_fallback),
            modifier = Modifier.restoreCategoryFocusOnLeft(tabFocusRequester),
        )
    }
    // Логи пишутся только при включённой записи (Общие → «Запись логов»).
    if (state.appLogRecordingEnabled) {
        SettingsDivider()
        AboutRow(
            label = stringResource(R.string.settings_logs_label),
            hint = stringResource(R.string.settings_logs_hint),
            modifier = Modifier.restoreCategoryFocusOnLeft(tabFocusRequester),
            onClick = { onEvent(SettingsState.Event.ShareLogsClicked) },
        )
    }
    SettingsDivider()
    AboutRow(
        label = stringResource(R.string.settings_feedback_label),
        hint = repositoryUrl,
        modifier = Modifier.restoreCategoryFocusOnLeft(tabFocusRequester),
        onClick = { context.openExternalUri(repositoryUrl) },
    )
    SettingsDivider()
    AboutRow(
        label = stringResource(R.string.settings_community_telegram_label),
        hint = COMMUNITY_TELEGRAM_HANDLE,
        modifier = Modifier.restoreCategoryFocusOnLeft(tabFocusRequester),
        onClick = { context.openExternalUri(COMMUNITY_TELEGRAM_URL) },
    )
    SettingsDivider()
    AboutRow(
        label = stringResource(R.string.settings_boosty_label),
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
