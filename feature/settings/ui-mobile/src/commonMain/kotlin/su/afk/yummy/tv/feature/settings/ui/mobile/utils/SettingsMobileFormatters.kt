package su.afk.yummy.tv.feature.settings.ui.mobile.utils

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.StayCurrentLandscape
import androidx.compose.material.icons.rounded.StayCurrentPortrait
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.theme.isDynamicColorSupported
import su.afk.yummy.tv.core.model.settings.AppTheme
import su.afk.yummy.tv.core.model.settings.BackgroundStyle
import su.afk.yummy.tv.core.model.settings.BrowserUserAgentProfile
import su.afk.yummy.tv.core.model.settings.LibraryTabKind
import su.afk.yummy.tv.core.model.settings.MobileNavigationBarStyle
import su.afk.yummy.tv.core.model.settings.NewEpisodesSource
import su.afk.yummy.tv.core.model.settings.PlayerBufferProfile
import su.afk.yummy.tv.core.model.settings.PlayerOrientationMode
import su.afk.yummy.tv.core.model.settings.PlayerSubtitleBackground
import su.afk.yummy.tv.core.model.settings.PlayerSubtitleTextColor
import su.afk.yummy.tv.core.model.settings.PosterCardSize
import su.afk.yummy.tv.core.model.settings.PreferredVideoQuality
import su.afk.yummy.tv.core.model.settings.YaniContentLanguage
import su.afk.yummy.tv.core.preferences.interface_mode.AppInterfaceMode
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_mobile_navigation_bar_floating
import su.afk.yummy.tv.feature.settings.resources.settings_mobile_navigation_bar_standard
import su.afk.yummy.tv.feature.settings.resources.settings_player_orientation_portrait
import su.afk.yummy.tv.feature.settings.resources.settings_player_orientation_portrait_hint
import su.afk.yummy.tv.feature.settings.resources.settings_player_orientation_sensor_landscape
import su.afk.yummy.tv.feature.settings.resources.settings_player_orientation_sensor_landscape_hint
import su.afk.yummy.tv.feature.settings.resources.settings_player_orientation_system
import su.afk.yummy.tv.feature.settings.resources.settings_player_orientation_system_hint
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.hint
import su.afk.yummy.tv.feature.settings.ui.common.android.utils.label


@Composable
internal fun PlayerOrientationMode.label(): String = stringResource(
    when (this) {
        PlayerOrientationMode.SYSTEM -> Res.string.settings_player_orientation_system
        PlayerOrientationMode.SENSOR_LANDSCAPE -> Res.string.settings_player_orientation_sensor_landscape
        PlayerOrientationMode.PORTRAIT -> Res.string.settings_player_orientation_portrait
    },
)

@Composable
internal fun PlayerOrientationMode.hint(): String = stringResource(
    when (this) {
        PlayerOrientationMode.SYSTEM -> Res.string.settings_player_orientation_system_hint
        PlayerOrientationMode.SENSOR_LANDSCAPE -> Res.string.settings_player_orientation_sensor_landscape_hint
        PlayerOrientationMode.PORTRAIT -> Res.string.settings_player_orientation_portrait_hint
    },
)

internal fun PlayerOrientationMode.icon(): ImageVector = when (this) {
    PlayerOrientationMode.SYSTEM -> Icons.Rounded.ScreenRotation
    PlayerOrientationMode.SENSOR_LANDSCAPE -> Icons.Rounded.StayCurrentLandscape
    PlayerOrientationMode.PORTRAIT -> Icons.Rounded.StayCurrentPortrait
}

@Composable
internal fun MobileNavigationBarStyle.label(): String = stringResource(
    when (this) {
        MobileNavigationBarStyle.STANDARD -> Res.string.settings_mobile_navigation_bar_standard
        MobileNavigationBarStyle.FLOATING -> Res.string.settings_mobile_navigation_bar_floating
    },
)
