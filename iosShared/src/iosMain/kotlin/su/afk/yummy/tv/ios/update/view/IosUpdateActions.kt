package su.afk.yummy.tv.ios.update.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.feature.update.resources.Res
import su.afk.yummy.tv.feature.update.resources.update_download_ipa
import su.afk.yummy.tv.feature.update.resources.update_later
import su.afk.yummy.tv.feature.update.resources.update_manual_open_releases
import su.afk.yummy.tv.feature.update.resources.update_open_github

@Composable
internal fun IosUpdateActions(
    downloadUrl: String,
    required: Boolean,
    onPrimaryAction: () -> Unit,
    onOpenReleases: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasValidUrl = downloadUrl.startsWith("http", ignoreCase = true)
    val isDirectIpa = hasValidUrl && downloadUrl.endsWith(".ipa", ignoreCase = true)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (hasValidUrl) {
            Button(
                onClick = onPrimaryAction,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(
                        if (isDirectIpa) Res.string.update_download_ipa else Res.string.update_open_github,
                    ),
                )
            }
        }
        if (!required) {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(Res.string.update_later))
            }
        }
        if (isDirectIpa || !hasValidUrl) {
            TextButton(onClick = onOpenReleases) {
                Text(text = stringResource(Res.string.update_manual_open_releases))
            }
        }
    }
}
