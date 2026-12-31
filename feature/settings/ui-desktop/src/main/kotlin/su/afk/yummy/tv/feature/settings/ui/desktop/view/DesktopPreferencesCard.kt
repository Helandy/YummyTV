package su.afk.yummy.tv.feature.settings.ui.desktop.view

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.settings_app
import su.afk.yummy.tv.core.model.settings.TorrServerCheckResult
import su.afk.yummy.tv.core.model.settings.TorrentIndexer
import su.afk.yummy.tv.core.model.settings.TorrentSettings
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.navigator.SettingsCategory
import su.afk.yummy.tv.feature.settings.ui.desktop.view.preferences.DesktopAboutPreferences
import su.afk.yummy.tv.feature.settings.ui.desktop.view.preferences.DesktopAppearancePreferences
import su.afk.yummy.tv.feature.settings.ui.desktop.view.preferences.DesktopGeneralPreferences
import su.afk.yummy.tv.feature.settings.ui.desktop.view.preferences.DesktopNotificationsPreferences
import su.afk.yummy.tv.feature.settings.ui.desktop.view.preferences.DesktopStoragePreferences
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes

@Composable
internal fun DesktopPreferencesCard(
    category: SettingsCategory,
    state: SettingsState.State,
    onEvent: (SettingsState.Event) -> Unit,
    probeTorrent: suspend (TorrentSettings, TorrentIndexer?) -> TorrServerCheckResult,
    cacheSize: suspend () -> String,
    shareDiagnostics: suspend () -> Unit,
    clearCaches: suspend () -> Unit,
    saveLog: suspend (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<StringResource?>(null) }

    SettingsCard(title = stringResource(DesktopRes.string.settings_app)) {
        when (category) {
            SettingsCategory.GENERAL -> DesktopGeneralPreferences(
                state = state,
                onMessage = { message = it },
                onEvent = onEvent,
            )

            SettingsCategory.APPEARANCE -> DesktopAppearancePreferences(state = state, onEvent = onEvent)

            SettingsCategory.STORAGE -> DesktopStoragePreferences(
                state = state,
                scope = scope,
                cacheSize = cacheSize,
                clearCaches = clearCaches,
                onMessage = { message = it },
                onEvent = onEvent,
            )

            SettingsCategory.ABOUT -> DesktopAboutPreferences(
                state = state,
                scope = scope,
                shareDiagnostics = shareDiagnostics,
                saveLog = saveLog,
                onMessage = { message = it },
                onEvent = onEvent,
            )

            SettingsCategory.NOTIFICATIONS -> DesktopNotificationsPreferences(state = state, onEvent = onEvent)

            SettingsCategory.TORRENT -> ServerAddressField(
                initial = state.torrent,
                onSave = { onEvent(SettingsState.Event.TorrentSettingsChanged(it)) },
                probe = probeTorrent,
            )

            else -> Unit
        }
        message?.let { Text(stringResource(it)) }
    }
}
