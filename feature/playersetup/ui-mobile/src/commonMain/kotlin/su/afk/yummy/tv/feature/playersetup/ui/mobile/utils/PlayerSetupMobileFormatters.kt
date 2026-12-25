package su.afk.yummy.tv.feature.playersetup.ui.mobile.utils

import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.feature.playersetup.resources.Res
import su.afk.yummy.tv.feature.playersetup.resources.player_setup_language_english
import su.afk.yummy.tv.feature.playersetup.resources.player_setup_language_russian
import su.afk.yummy.tv.feature.playersetup.resources.player_setup_language_ukrainian
import su.afk.yummy.tv.feature.playersetup.resources.player_setup_mobile_orientation_portrait
import su.afk.yummy.tv.feature.playersetup.resources.player_setup_mobile_orientation_portrait_hint
import su.afk.yummy.tv.feature.playersetup.resources.player_setup_mobile_orientation_sensor_landscape
import su.afk.yummy.tv.feature.playersetup.resources.player_setup_mobile_orientation_sensor_landscape_hint
import su.afk.yummy.tv.feature.playersetup.resources.player_setup_mobile_orientation_system
import su.afk.yummy.tv.feature.playersetup.resources.player_setup_mobile_orientation_system_hint
import su.afk.yummy.tv.feature.playersetup.resources.player_setup_mobile_quality_best_hint
import su.afk.yummy.tv.feature.playersetup.resources.player_setup_quality_best
import su.afk.yummy.tv.feature.playersetup.resources.player_setup_quality_hint

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.StayCurrentLandscape
import androidx.compose.material.icons.rounded.StayCurrentPortrait
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import su.afk.yummy.tv.core.model.settings.PlayerOrientationMode
import su.afk.yummy.tv.core.model.settings.PreferredVideoQuality
import su.afk.yummy.tv.core.model.settings.YaniContentLanguage

@Composable
internal fun PreferredVideoQuality.setupLabel(): String =
    height?.let { "${it}p" } ?: stringResource(Res.string.player_setup_quality_best)

@Composable
internal fun PlayerOrientationMode.setupLabel(): String = stringResource(
    when (this) {
        PlayerOrientationMode.SYSTEM -> Res.string.player_setup_mobile_orientation_system
        PlayerOrientationMode.SENSOR_LANDSCAPE -> Res.string.player_setup_mobile_orientation_sensor_landscape
        PlayerOrientationMode.PORTRAIT -> Res.string.player_setup_mobile_orientation_portrait
    },
)

internal fun PlayerOrientationMode.setupIcon(): ImageVector = when (this) {
    PlayerOrientationMode.SYSTEM -> Icons.Rounded.ScreenRotation
    PlayerOrientationMode.SENSOR_LANDSCAPE -> Icons.Rounded.StayCurrentLandscape
    PlayerOrientationMode.PORTRAIT -> Icons.Rounded.StayCurrentPortrait
}

@Composable
internal fun YaniContentLanguage.setupLabel(): String = stringResource(
    when (this) {
        YaniContentLanguage.RUSSIAN -> Res.string.player_setup_language_russian
        YaniContentLanguage.ENGLISH -> Res.string.player_setup_language_english
        YaniContentLanguage.UKRAINIAN -> Res.string.player_setup_language_ukrainian
    },
)

@Composable
internal fun PlayerOrientationMode.setupHint(): String = stringResource(
    when (this) {
        PlayerOrientationMode.SYSTEM -> Res.string.player_setup_mobile_orientation_system_hint
        PlayerOrientationMode.SENSOR_LANDSCAPE -> Res.string.player_setup_mobile_orientation_sensor_landscape_hint
        PlayerOrientationMode.PORTRAIT -> Res.string.player_setup_mobile_orientation_portrait_hint
    },
)

@Composable
internal fun PreferredVideoQuality.setupHint(): String = stringResource(
    if (this == PreferredVideoQuality.BEST) {
        Res.string.player_setup_mobile_quality_best_hint
    } else {
        Res.string.player_setup_quality_hint
    },
)
