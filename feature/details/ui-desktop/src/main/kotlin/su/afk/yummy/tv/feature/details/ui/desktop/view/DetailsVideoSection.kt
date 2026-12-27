package su.afk.yummy.tv.feature.details.ui.desktop.view

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopTonalPill
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_blogger_videos
import su.afk.yummy.tv.feature.details.details.DetailsState
import su.afk.yummy.tv.feature.details.resources.Res as DetailsRes
import su.afk.yummy.tv.feature.details.resources.details_trailers

@Composable
internal fun DetailsVideoSection(onEvent: (DetailsState.Event) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        DesktopTonalPill(
            text = stringResource(DetailsRes.string.details_trailers),
            icon = DesktopIcons.Video,
            onClick = { onEvent(DetailsState.Event.TrailersSelected) },
            modifier = Modifier.testTag("title_trailers"),
        )
        DesktopTonalPill(
            text = stringResource(Res.string.desktop_blogger_videos),
            icon = DesktopIcons.Player,
            onClick = { onEvent(DetailsState.Event.BloggerVideosSelected) },
            modifier = Modifier.testTag("title_blogger_videos"),
        )
    }
}
