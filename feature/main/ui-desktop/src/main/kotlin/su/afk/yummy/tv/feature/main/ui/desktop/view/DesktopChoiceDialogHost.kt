package su.afk.yummy.tv.feature.main.ui.desktop.view

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.dialog.ChoiceDialogCenter
import su.afk.yummy.tv.core.designsystem.dialog.ChoiceDialogState

@Composable
internal fun DesktopChoiceDialogHost() {
    DisposableEffect(Unit) {
        ChoiceDialogCenter.attachHost()
        onDispose { ChoiceDialogCenter.detachHost() }
    }
    val pending by ChoiceDialogCenter.pending.collectAsState()
    val request = pending ?: return
    key(request) {
        val state by request.state.collectAsState()
        val cancel = { ChoiceDialogCenter.answer(request, null) }
        AlertDialog(
            onDismissRequest = { cancel() },
            title = { Text(request.title) },
            text = {
                when (val current = state) {
                    is ChoiceDialogState.Items -> LazyColumn(Modifier.heightIn(max = 440.dp)) {
                        items(current.items) { item ->
                            TextButton(
                                modifier = Modifier.fillMaxWidth().testTag("sourceChoice_${item.id}"),
                                onClick = { ChoiceDialogCenter.answer(request, item.id) },
                            ) {
                                Column(Modifier.fillMaxWidth()) {
                                    Text(item.title)
                                    if (item.subtitle.isNotBlank()) Text(item.subtitle)
                                    val info = item.markers + item.badges + item.stats.map { it.text }
                                    if (info.isNotEmpty()) Text(info.joinToString(" · "))
                                    item.warnings.forEach { Text(it, color = MaterialTheme.colorScheme.error) }
                                }
                            }
                        }
                    }

                    is ChoiceDialogState.Message -> Text(current.text)
                    is ChoiceDialogState.Progress -> Text(current.text)
                    else -> CircularProgressIndicator()
                }
            },
            confirmButton = {
                (state as? ChoiceDialogState.Message)?.retryText?.let { label ->
                    TextButton(
                        modifier = Modifier.testTag("sourceChoiceRetry"),
                        onClick = { ChoiceDialogCenter.answer(request, ChoiceDialogCenter.RETRY_ID) },
                    ) { Text(label) }
                }
            },
            dismissButton = {
                TextButton(onClick = { cancel() }, modifier = Modifier.testTag("sourceChoiceCancel")) {
                    Text(request.cancelText)
                }
            },
        )
    }
}
