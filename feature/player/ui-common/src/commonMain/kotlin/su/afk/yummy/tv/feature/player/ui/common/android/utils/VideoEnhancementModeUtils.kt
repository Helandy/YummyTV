package su.afk.yummy.tv.feature.player.ui.common.android.utils

import su.afk.yummy.tv.feature.player.resources.Res
import su.afk.yummy.tv.feature.player.resources.player_toggle_off
import su.afk.yummy.tv.feature.player.resources.player_video_enhancement_quality
import su.afk.yummy.tv.feature.player.resources.player_video_enhancement_sharpen

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.model.settings.VideoEnhancementMode

/** Название режима улучшения видео в меню плеера. */
@Composable
fun VideoEnhancementMode.label(): String = stringResource(
    when (this) {
        VideoEnhancementMode.OFF -> Res.string.player_toggle_off
        VideoEnhancementMode.SHARPEN -> Res.string.player_video_enhancement_sharpen
        VideoEnhancementMode.QUALITY -> Res.string.player_video_enhancement_quality
    },
)

/** Иконка режима улучшения видео в меню плеера. */
fun VideoEnhancementMode.icon(): ImageVector = when (this) {
    VideoEnhancementMode.OFF -> Icons.Filled.Block
    VideoEnhancementMode.SHARPEN -> Icons.Filled.AutoFixHigh
    VideoEnhancementMode.QUALITY -> Icons.Filled.HighQuality
}
