package su.afk.yummy.tv.feature.settings.desktop.view

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.*
import su.afk.yummy.tv.core.model.settings.*
import su.afk.yummy.tv.feature.settings.DesktopPreferencesViewModel

@Composable
internal fun ServerAddressField(settings: DesktopPreferencesViewModel) {
    val scope = rememberCoroutineScope()
    val stored by settings.torrentSettings.collectAsState(null)
    val initial = stored ?: return
    var draft by remember(initial) { mutableStateOf(initial) }
    var result by remember(draft) { mutableStateOf<Pair<String, TorrServerCheckResult>?>(null) }
    var busy by remember { mutableStateOf(false) }
    fun test(index: TorrentIndexer?) {
        val snapshot = draft
        busy = true
        scope.launch {
            try {
                val status = settings.probe(snapshot, index)
                if (draft == snapshot) result = (index?.name ?: "TorrServer") to status
            } finally { busy = false }
        }
    }
    FilterChip(draft.enabled, { draft = draft.copy(enabled = !draft.enabled) },
        { Text(stringResource(Res.string.tor_use)) }, modifier = Modifier.testTag("torrentEnabled"))
    TorrentInput("torrAddress", stringResource(Res.string.server_address), draft.torrServerUrl) {
        draft = draft.copy(torrServerUrl = it.trim(), torrServerUser = "", torrServerPassword = "")
    }
    TorrentInput("torrUser", stringResource(Res.string.tor_user), draft.torrServerUser) { draft = draft.copy(torrServerUser = it) }
    TorrentInput("torrPassword", stringResource(Res.string.tor_pass), draft.torrServerPassword, true) { draft = draft.copy(torrServerPassword = it) }
    OutlinedButton(onClick = { test(null) }, enabled = !busy && draft.torrServerUrl.isNotBlank(), modifier = Modifier.testTag("checkServer")) {
        Text(stringResource(Res.string.action_server))
    }
    TorrentIndexer.entries.forEach { index ->
        val jack = index == TorrentIndexer.JACKETT
        val enabled = if (jack) draft.jackettEnabled else draft.jacRedEnabled
        FilterChip(enabled, { draft = if (jack) draft.copy(jackettEnabled = !enabled) else draft.copy(jacRedEnabled = !enabled) },
            { Text(index.name) }, modifier = Modifier.testTag("index_${index.name}"))
        if (enabled) {
            TorrentInput("url_${index.name}", "${index.name} URL", if (jack) draft.jackettUrl else draft.jacRedUrl) {
                draft = if (jack) draft.copy(jackettUrl = it.trim(), jackettApiKey = "") else draft.copy(jacRedUrl = it.trim())
            }
            if (jack) TorrentInput("jackettKey", "Jackett API", draft.jackettApiKey, true) { draft = draft.copy(jackettApiKey = it) }
            TextButton(onClick = { test(index) }, enabled = !busy, modifier = Modifier.testTag("probe_${index.name}")) {
                Text(stringResource(Res.string.tor_check) + " " + index.name)
            }
        }
    }
    result?.let { (name, status) ->
        Text(name + " · " + when (status) {
            is TorrServerCheckResult.Ok -> stringResource(Res.string.server_ok)
            TorrServerCheckResult.Unauthorized -> "401 / 403"
            TorrServerCheckResult.Unreachable -> stringResource(Res.string.account_error)
            is TorrServerCheckResult.UnexpectedResponse -> status.httpCode.toString()
        })
    }
    TorrentSort.entries.forEach { sort ->
        FilterChip(draft.sort == sort, { draft = draft.copy(sort = sort) }, { Text(sort.name) }, modifier = Modifier.testTag("torrentSort_$sort"))
    }
    FilterChip(draft.sortReversed, { draft = draft.copy(sortReversed = !draft.sortReversed) },
        { Text(stringResource(Res.string.tor_sort)) }, modifier = Modifier.testTag("reverseSort"))
    Button(onClick = { scope.launch { settings.saveTorrent(draft) } }, enabled = !busy && draft != initial,
        modifier = Modifier.testTag("saveServer")) {
        Text(stringResource(if (draft.torrServerUrl != initial.torrServerUrl && initial.torrServerPassword.isNotBlank())
            Res.string.server_replace else Res.string.settings_save))
    }
}

@Composable
private fun TorrentInput(tag: String, label: String, value: String, secret: Boolean = false, change: (String) -> Unit) {
    OutlinedTextField(value, change, singleLine = true, label = { Text(label) }, modifier = Modifier.testTag(tag),
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None)
}
