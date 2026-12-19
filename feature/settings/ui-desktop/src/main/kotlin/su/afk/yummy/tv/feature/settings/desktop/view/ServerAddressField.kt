package su.afk.yummy.tv.feature.settings.desktop.view

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes
import su.afk.yummy.tv.core.designsystem.desktop.*
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.feature.settings.desktop.utils.checkTorrServer
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.*

@Composable
internal fun ServerAddressField(settings: SettingsStore) {
    val scope = rememberCoroutineScope()
    val configuration by settings.torrentSettings.collectAsState(null)
    val initial = configuration ?: return
    var address by remember(initial.torrServerUrl) { mutableStateOf(initial.torrServerUrl) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<Int?>(null) }
    OutlinedTextField(
        value = address, onValueChange = { address = it; status = null }, enabled = !busy, singleLine = true,
        label = { Text(stringResource(DesktopRes.string.server_address)) },
        modifier = Modifier.testTag("torrAddress"),
    )
    OutlinedButton(
        modifier = Modifier.testTag("checkServer"), enabled = !busy && address.isNotBlank(),
        onClick = {
            scope.launch {
                busy = true
                try {
                    val url = address.trim().trimEnd('/')
                    status = checkTorrServer(url)
                } finally { busy = false }
            }
        },
    ) { Text(stringResource(if (busy) Res.string.settings_torrent_check_checking else DesktopRes.string.action_server)) }
    val candidate = address.trim().trimEnd('/')
    if ((status ?: 0) in 200..299 && candidate != initial.torrServerUrl.trimEnd('/')) {
        val hasCredentials = initial.torrServerUser.isNotEmpty() || initial.torrServerPassword.isNotEmpty()
        Button(
            modifier = Modifier.testTag("saveServer"),
            enabled = !busy,
            onClick = {
                scope.launch {
                    settings.setTorrentSettings(
                        initial.copy(torrServerUrl = candidate, torrServerUser = "", torrServerPassword = "")
                    )
                }
            },
        ) {
            Text(stringResource(if (hasCredentials) DesktopRes.string.server_replace else DesktopRes.string.settings_save))
        }
    }
    status?.let { code ->
        Text(when (code) {
            in 200..299 -> stringResource(DesktopRes.string.server_ok)
            401, 403 -> stringResource(Res.string.settings_torrent_check_unauthorized)
            0 -> stringResource(Res.string.settings_torrent_check_unreachable)
            else -> stringResource(Res.string.settings_torrent_check_unexpected, code)
        })
    }
}
