package su.afk.yummy.tv.feature.settings.ui.desktop.view

import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.account_error
import su.afk.yummy.tv.core.designsystem.desktop.action_server
import su.afk.yummy.tv.core.designsystem.desktop.server_address
import su.afk.yummy.tv.core.designsystem.desktop.server_ok
import su.afk.yummy.tv.core.designsystem.desktop.server_replace
import su.afk.yummy.tv.core.designsystem.desktop.settings_save
import su.afk.yummy.tv.core.designsystem.desktop.tor_check
import su.afk.yummy.tv.core.designsystem.desktop.tor_pass
import su.afk.yummy.tv.core.designsystem.desktop.tor_sort
import su.afk.yummy.tv.core.designsystem.desktop.tor_use
import su.afk.yummy.tv.core.designsystem.desktop.tor_user
import su.afk.yummy.tv.core.model.settings.TorrServerCheckResult
import su.afk.yummy.tv.core.model.settings.TorrentIndexer
import su.afk.yummy.tv.core.model.settings.TorrentSettings
import su.afk.yummy.tv.core.model.settings.TorrentSort

@Composable
internal fun ServerAddressField(
    initial: TorrentSettings,
    onSave: (TorrentSettings) -> Unit,
    probe: suspend (TorrentSettings, TorrentIndexer?) -> TorrServerCheckResult,
) {
    val scope = rememberCoroutineScope()
    var draft by remember(initial) { mutableStateOf(initial) }
    var result by remember(draft) { mutableStateOf<Pair<String, TorrServerCheckResult>?>(null) }
    var busy by remember { mutableStateOf(false) }
    fun test(index: TorrentIndexer?) {
        val snapshot = draft
        busy = true
        scope.launch {
            try {
                val status = probe(snapshot, index)
                if (draft == snapshot) result = (index?.name ?: "TorrServer") to status
            } finally {
                busy = false
            }
        }
    }
    FilterChip(
        draft.enabled,
        { draft = draft.copy(enabled = !draft.enabled) },
        { Text(stringResource(Res.string.tor_use)) },
        modifier = Modifier.testTag("torrentEnabled"),
    )
    TorrentInput("torrAddress", stringResource(Res.string.server_address), draft.torrServerUrl) {
        draft = draft.copy(torrServerUrl = it.trim(), torrServerUser = "", torrServerPassword = "")
    }
    TorrentInput("torrUser", stringResource(Res.string.tor_user), draft.torrServerUser) {
        draft =
            draft.copy(torrServerUser = it)
    }
    TorrentInput("torrPassword", stringResource(Res.string.tor_pass), draft.torrServerPassword, true) {
        draft =
            draft.copy(torrServerPassword = it)
    }
    OutlinedButton(onClick = {
        test(null)
    }, enabled = !busy && draft.torrServerUrl.isNotBlank(), modifier = Modifier.testTag("checkServer")) {
        Text(stringResource(Res.string.action_server))
    }
    TorrentIndexer.entries.forEach { index ->
        val jack = index == TorrentIndexer.JACKETT
        val enabled = if (jack) draft.jackettEnabled else draft.jacRedEnabled
        FilterChip(
            enabled,
            { draft = if (jack) draft.copy(jackettEnabled = !enabled) else draft.copy(jacRedEnabled = !enabled) },
            { Text(index.name) },
            modifier = Modifier.testTag("index_${index.name}"),
        )
        if (enabled) {
            TorrentInput("url_${index.name}", "${index.name} URL", if (jack) draft.jackettUrl else draft.jacRedUrl) {
                draft =
                    if (jack) {
                        draft.copy(
                            jackettUrl = it.trim(),
                            jackettApiKey = "",
                        )
                    } else {
                        draft.copy(jacRedUrl = it.trim())
                    }
            }
            if (jack) {
                TorrentInput("jackettKey", "Jackett API", draft.jackettApiKey, true) {
                    draft =
                        draft.copy(jackettApiKey = it)
                }
            }
            TextButton(onClick = { test(index) }, enabled = !busy, modifier = Modifier.testTag("probe_${index.name}")) {
                Text(stringResource(Res.string.tor_check) + " " + index.name)
            }
        }
    }
    result?.let { (name, status) ->
        Text(
            name + " · " + when (status) {
                is TorrServerCheckResult.Ok -> stringResource(Res.string.server_ok)
                TorrServerCheckResult.Unauthorized -> "401 / 403"
                TorrServerCheckResult.Unreachable -> stringResource(Res.string.account_error)
                is TorrServerCheckResult.UnexpectedResponse -> status.httpCode.toString()
            },
        )
    }
    TorrentSort.entries.forEach { sort ->
        FilterChip(draft.sort == sort, {
            draft = draft.copy(sort = sort)
        }, { Text(sort.name) }, modifier = Modifier.testTag("torrentSort_$sort"))
    }
    FilterChip(
        draft.sortReversed,
        { draft = draft.copy(sortReversed = !draft.sortReversed) },
        { Text(stringResource(Res.string.tor_sort)) },
        modifier = Modifier.testTag("reverseSort"),
    )
    Button(
        onClick = { onSave(draft) },
        enabled = !busy && draft != initial,
        modifier = Modifier.testTag("saveServer"),
    ) {
        Text(
            stringResource(
                if (draft.torrServerUrl != initial.torrServerUrl && initial.torrServerPassword.isNotBlank()) {
                    Res.string.server_replace
                } else {
                    Res.string.settings_save
                },
            ),
        )
    }
}

@Composable
private fun TorrentInput(
    tag: String,
    label: String,
    value: String,
    secret: Boolean = false,
    change: (String) -> Unit,
) {
    OutlinedTextField(
        value,
        change,
        singleLine = true,
        label = { Text(label) },
        modifier = Modifier.testTag(tag),
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
    )
}
