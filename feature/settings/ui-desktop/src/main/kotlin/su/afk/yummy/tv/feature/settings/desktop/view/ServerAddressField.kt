package su.afk.yummy.tv.feature.settings.desktop.view

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.*
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes
import su.afk.yummy.tv.core.model.settings.TorrServerCheckResult
import su.afk.yummy.tv.feature.settings.DesktopPreferencesViewModel
import su.afk.yummy.tv.feature.settings.resources.*
import su.afk.yummy.tv.feature.settings.resources.Res

@Composable
internal fun ServerAddressField(settings: DesktopPreferencesViewModel) {
    val scope = rememberCoroutineScope()
    val configuration by settings.torrentSettings.collectAsState(null)
    val initial = configuration ?: return
    var address by remember(initial.torrServerUrl) { mutableStateOf(initial.torrServerUrl) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<TorrServerCheckResult?>(null) }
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
                    status = settings.checkServer(url)
                } finally { busy = false }
            }
        },
    ) { Text(stringResource(if (busy) Res.string.settings_torrent_check_checking else DesktopRes.string.action_server)) }
    val candidate = address.trim().trimEnd('/')
    if (status is TorrServerCheckResult.Ok && candidate != initial.torrServerUrl.trimEnd('/')) {
        val hasCredentials = initial.torrServerUser.isNotEmpty() || initial.torrServerPassword.isNotEmpty()
        Button(
            modifier = Modifier.testTag("saveServer"),
            enabled = !busy,
            onClick = {
                scope.launch {
                    settings.replaceServer(candidate, initial)
                }
            },
        ) {
            Text(stringResource(if (hasCredentials) DesktopRes.string.server_replace else DesktopRes.string.settings_save))
        }
    }
    status?.let { code ->
        Text(when (code) {
            is TorrServerCheckResult.Ok -> stringResource(DesktopRes.string.server_ok)
            TorrServerCheckResult.Unauthorized -> stringResource(Res.string.settings_torrent_check_unauthorized)
            TorrServerCheckResult.Unreachable -> stringResource(Res.string.settings_torrent_check_unreachable)
            is TorrServerCheckResult.UnexpectedResponse -> stringResource(Res.string.settings_torrent_check_unexpected, code.httpCode)
        })
    }
}
