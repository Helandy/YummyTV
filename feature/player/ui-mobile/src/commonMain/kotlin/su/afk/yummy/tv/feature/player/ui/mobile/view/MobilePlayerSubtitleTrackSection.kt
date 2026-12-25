package su.afk.yummy.tv.feature.player.ui.mobile.view

import su.afk.yummy.tv.feature.player.resources.Res
import su.afk.yummy.tv.feature.player.resources.player_subtitle_track_title

import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.Icons
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource

/** Выбор дорожки субтитров («Выкл» первым пунктом) в боковой панели плеера. */
@Composable
internal fun MobilePlayerSubtitleTrackSection(
    trackNames: List<String>,
    selectedIndex: Int,
    onTrackSelected: (Int) -> Unit,
) {
    MobilePlayerSettingsSection(
        title = stringResource(Res.string.player_subtitle_track_title),
        icon = Icons.Filled.Subtitles,
    ) {
        trackNames.forEachIndexed { index, name ->
            MobilePlayerSelectionRow(
                label = name,
                selected = index == selectedIndex,
                onClick = { onTrackSelected(index) },
            )
        }
    }
}
