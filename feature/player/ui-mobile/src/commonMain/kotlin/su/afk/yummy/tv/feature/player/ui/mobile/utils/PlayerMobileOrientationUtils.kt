package su.afk.yummy.tv.feature.player.ui.mobile.utils

import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.tv.feature.player.resources.Res
import su.afk.yummy.tv.feature.player.resources.player_mobile_orientation_portrait
import su.afk.yummy.tv.feature.player.resources.player_mobile_orientation_portrait_hint
import su.afk.yummy.tv.feature.player.resources.player_mobile_orientation_sensor_landscape
import su.afk.yummy.tv.feature.player.resources.player_mobile_orientation_sensor_landscape_hint
import su.afk.yummy.tv.feature.player.resources.player_mobile_orientation_system
import su.afk.yummy.tv.feature.player.resources.player_mobile_orientation_system_hint

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.StayCurrentLandscape
import androidx.compose.material.icons.rounded.StayCurrentPortrait
import androidx.compose.ui.graphics.vector.ImageVector
import su.afk.yummy.tv.core.model.settings.PlayerOrientationMode

internal val PlayerOrientationMode.labelRes: StringResource
    get() = when (this) {
        PlayerOrientationMode.SYSTEM -> Res.string.player_mobile_orientation_system
        PlayerOrientationMode.SENSOR_LANDSCAPE -> Res.string.player_mobile_orientation_sensor_landscape
        PlayerOrientationMode.PORTRAIT -> Res.string.player_mobile_orientation_portrait
    }

internal val PlayerOrientationMode.hintRes: StringResource
    get() = when (this) {
        PlayerOrientationMode.SYSTEM -> Res.string.player_mobile_orientation_system_hint
        PlayerOrientationMode.SENSOR_LANDSCAPE -> Res.string.player_mobile_orientation_sensor_landscape_hint
        PlayerOrientationMode.PORTRAIT -> Res.string.player_mobile_orientation_portrait_hint
    }

internal val PlayerOrientationMode.icon: ImageVector
    get() = when (this) {
        PlayerOrientationMode.SYSTEM -> Icons.Rounded.ScreenRotation
        PlayerOrientationMode.SENSOR_LANDSCAPE -> Icons.Rounded.StayCurrentLandscape
        PlayerOrientationMode.PORTRAIT -> Icons.Rounded.StayCurrentPortrait
    }
