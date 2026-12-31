package su.afk.yummy.tv.feature.main.ui.desktop.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_retry

@Composable
internal fun RowActions(
    onBack: () -> Unit,
    onRetry: (() -> Unit)?,
) {
    androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(onClick = onBack, modifier = Modifier.testTag("desktopErrorBack")) {
            Text(stringResource(Res.string.desktop_back))
        }
        if (onRetry != null) {
            Button(onClick = onRetry, modifier = Modifier.testTag("desktopErrorRetry")) {
                Text(stringResource(Res.string.desktop_retry))
            }
        }
    }
}
