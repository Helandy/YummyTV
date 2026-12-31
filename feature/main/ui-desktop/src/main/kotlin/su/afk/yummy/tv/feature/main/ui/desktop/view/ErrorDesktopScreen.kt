package su.afk.yummy.tv.feature.main.ui.desktop.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error_title
import su.afk.yummy.tv.core.model.ErrorItem

@Composable
fun ErrorDesktopScreen(
    error: ErrorItem,
    onBack: () -> Unit,
    onRetry: (() -> Unit)?,
) {
    BaseDesktopScreen(
        topBar = {
            Text(stringResource(Res.string.desktop_error_title), style = MaterialTheme.typography.headlineSmall)
        },
    ) {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Text(
                text = error.message.ifBlank { stringResource(Res.string.desktop_error) },
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.testTag("desktopErrorMessage"),
            )
            RowActions(onBack = onBack, onRetry = onRetry)
        }
    }
}
