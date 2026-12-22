package su.afk.yummy.tv.feature.details.ui.desktop.view

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_blogger_videos
import su.afk.yummy.tv.feature.details.details.DetailsState
import su.afk.yummy.tv.feature.details.resources.Res as DetailsRes
import su.afk.yummy.tv.feature.details.resources.details_trailers

@Composable
internal fun DetailsVideoSection(onEvent: (DetailsState.Event) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedButton(onClick = { onEvent(DetailsState.Event.TrailersSelected) }, modifier = Modifier.testTag("title_trailers")) {
            Text(stringResource(DetailsRes.string.details_trailers))
        }
        OutlinedButton(
            onClick = { onEvent(DetailsState.Event.BloggerVideosSelected) },
            modifier = Modifier.testTag("title_blogger_videos"),
        ) { Text(stringResource(Res.string.desktop_blogger_videos)) }
    }
}
