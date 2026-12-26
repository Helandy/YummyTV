package su.afk.yummy.tv.ios.update.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.feature.update.resources.Res
import su.afk.yummy.tv.feature.update.resources.update_updates_count
import su.afk.yummy.tv.feature.update.resources.update_version
import su.afk.yummy.tv.feature.update.resources.update_version_beta

@Composable
internal fun IosUpdateHeader(
    version: String,
    isPrerelease: Boolean,
    updatesCount: Int,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (version.isNotBlank()) {
            Text(
                text = if (isPrerelease) {
                    stringResource(Res.string.update_version_beta, version.substringBefore('-'))
                } else {
                    stringResource(Res.string.update_version, version)
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        if (updatesCount > 1) {
            Text(
                text = pluralStringResource(
                    Res.plurals.update_updates_count,
                    updatesCount,
                    updatesCount,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
