package su.afk.yummy.tv.feature.videodownload.ui.mobile.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.model.anime.EpisodeFlags
import su.afk.yummy.tv.feature.videodownload.resources.Res
import su.afk.yummy.tv.feature.videodownload.resources.video_download_episode_flag_filler
import su.afk.yummy.tv.feature.videodownload.resources.video_download_episode_flag_recap
private val FillerColor = Color(0xFFFFC107)
private val RecapColor = Color(0xFF90CAF9)

/** Пометка серии из MyAnimeList: «Филлер» важнее «Рекапа», если выставлены обе. */
@Composable
internal fun VideoDownloadEpisodeFlagBadge(
    flags: EpisodeFlags,
    modifier: Modifier = Modifier,
) {
    val (label, color) = when {
        flags.filler -> stringResource(Res.string.video_download_episode_flag_filler) to FillerColor
        flags.recap -> stringResource(Res.string.video_download_episode_flag_recap) to RecapColor
        else -> return
    }
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.72f), RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}
