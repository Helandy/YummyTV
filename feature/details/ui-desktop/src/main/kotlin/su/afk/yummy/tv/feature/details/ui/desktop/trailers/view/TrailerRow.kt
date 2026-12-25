package su.afk.yummy.tv.feature.details.ui.desktop.trailers.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes
import su.afk.yummy.tv.core.designsystem.desktop.desktop_browser
import su.afk.yummy.tv.core.model.anime.AnimeTrailer

@Composable
internal fun TrailerRow(trailer: AnimeTrailer, open: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(trailer.youtubeVideoId?.let { "YouTube · $it" } ?: trailer.iframeUrl, maxLines = 2)
            Text(trailer.externalWatchUrl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
        OutlinedButton(onClick = open, modifier = Modifier.testTag("openTrailer")) {
            Text(stringResource(DesktopRes.string.desktop_browser))
        }
    }
}
