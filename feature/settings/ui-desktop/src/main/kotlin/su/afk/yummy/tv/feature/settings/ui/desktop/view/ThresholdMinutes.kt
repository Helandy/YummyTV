package su.afk.yummy.tv.feature.settings.ui.desktop.view

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_watched_minutes_value

@Composable
internal fun ThresholdMinutes(
    tag: String,
    label: StringResource,
    value: Int,
    range: IntRange,
    change: (Int) -> Unit,
) {
    Text(stringResource(label), style = MaterialTheme.typography.titleMedium)
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(
            enabled = value > range.first,
            onClick = { change(value - 1) },
            modifier = Modifier.testTag("thresholdMinus_$tag"),
        ) { Text("−") }
        Text(stringResource(Res.string.settings_watched_minutes_value, value), modifier = Modifier.weight(1f))
        TextButton(
            enabled = value < range.last,
            onClick = { change(value + 1) },
            modifier = Modifier.testTag("thresholdPlus_$tag"),
        ) { Text("+") }
    }
}
