package su.afk.yummy.tv.feature.settings.ui.desktop.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.desktop.DesktopTonalPill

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
    Surface(
        modifier = Modifier.fillMaxWidth().testTag(tag),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "${index + 1}.",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                )
                status?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Switch(
                checked = enabled,
                onCheckedChange = onEnabled,
                modifier = Modifier.testTag("${tag}_enabled"),
            )
            DesktopTonalPill(
                text = "↑",
                enabled = index > 0,
                onClick = { onMove(-1) },
                height = 34.dp,
                modifier = Modifier.testTag("${tag}_up"),
            )
            DesktopTonalPill(
                text = "↓",
                enabled = index < lastIndex,
                onClick = { onMove(1) },
                height = 34.dp,
                modifier = Modifier.testTag("${tag}_down"),
            )
        }
    }
}
