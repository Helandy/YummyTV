package su.afk.yummy.tv.feature.player.ui.mobile.utils

import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.tv.feature.player.resources.Res
import su.afk.yummy.tv.feature.player.resources.player_resize_crop
import su.afk.yummy.tv.feature.player.resources.player_resize_fit
import su.afk.yummy.tv.feature.player.resources.player_resize_stretch
import su.afk.yummy.tv.feature.player.resources.player_resize_zoom

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.ui.graphics.vector.ImageVector
import su.afk.yummy.tv.core.model.settings.PlayerResizeMode

/** Порядок кнопок масштаба — тот же, что в меню на ТВ: зум последним. */
internal val mobileResizeModeOrder = listOf(
    PlayerResizeMode.FIT,
    PlayerResizeMode.CROP,
    PlayerResizeMode.STRETCH,
    PlayerResizeMode.ZOOM,
)

internal fun PlayerResizeMode.mobileResizeLabelRes(): StringResource = when (this) {
    PlayerResizeMode.FIT -> Res.string.player_resize_fit
    PlayerResizeMode.ZOOM -> Res.string.player_resize_zoom
    PlayerResizeMode.STRETCH -> Res.string.player_resize_stretch
    PlayerResizeMode.CROP -> Res.string.player_resize_crop
}

internal fun PlayerResizeMode.mobileResizeIcon(): ImageVector = when (this) {
    PlayerResizeMode.FIT -> Icons.Filled.FitScreen
    PlayerResizeMode.ZOOM -> Icons.Filled.ZoomIn
    PlayerResizeMode.STRETCH -> Icons.Filled.OpenInFull
    PlayerResizeMode.CROP -> Icons.Filled.Crop
}
