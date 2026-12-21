package su.afk.yummy.tv.feature.settings.ui.desktop.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

@Composable
internal fun StructureRow(
    title: String,
    index: Int,
    lastIndex: Int,
    enabled: Boolean,
    tag: String,
    onEnabled: (Boolean) -> Unit,
    onMove: (Int) -> Unit,
    status: String? = null,
) {
    Row(
        Modifier.fillMaxWidth().testTag(tag).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("${index + 1}.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(Modifier.weight(1f)) {
            Text(title)
            status?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Switch(checked = enabled, onCheckedChange = onEnabled, modifier = Modifier.testTag("${tag}_enabled"))
        OutlinedButton(onClick = { onMove(-1) }, modifier = Modifier.testTag("${tag}_up"), enabled = index > 0) { Text("↑") }
        OutlinedButton(onClick = { onMove(1) }, modifier = Modifier.testTag("${tag}_down"), enabled = index < lastIndex) { Text("↓") }
    }
}
