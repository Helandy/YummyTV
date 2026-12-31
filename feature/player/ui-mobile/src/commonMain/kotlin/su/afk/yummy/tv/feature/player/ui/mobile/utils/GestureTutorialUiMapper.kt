package su.afk.yummy.tv.feature.player.ui.mobile.utils

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.feature.player.resources.Res
import su.afk.yummy.tv.feature.player.resources.player_mobile_gesture_tutorial_hold_description
import su.afk.yummy.tv.feature.player.resources.player_mobile_gesture_tutorial_hold_title
import su.afk.yummy.tv.feature.player.resources.player_mobile_gesture_tutorial_seek_description
import su.afk.yummy.tv.feature.player.resources.player_mobile_gesture_tutorial_seek_title
import su.afk.yummy.tv.feature.player.resources.player_mobile_gesture_tutorial_tap_description
import su.afk.yummy.tv.feature.player.resources.player_mobile_gesture_tutorial_tap_title
import su.afk.yummy.tv.feature.player.resources.player_mobile_gesture_tutorial_vertical_description
import su.afk.yummy.tv.feature.player.resources.player_mobile_gesture_tutorial_vertical_title
import su.afk.yummy.tv.feature.player.resources.player_mobile_gesture_tutorial_zoom_description
import su.afk.yummy.tv.feature.player.resources.player_mobile_gesture_tutorial_zoom_title
import su.afk.yummy.tv.feature.player.ui.mobile.model.GestureTutorialStep

@Composable
internal fun GestureTutorialStep.text(): Pair<String, String> = when (this) {
    GestureTutorialStep.Tap -> stringResource(
        Res.string.player_mobile_gesture_tutorial_tap_title,
    ) to stringResource(Res.string.player_mobile_gesture_tutorial_tap_description)

    GestureTutorialStep.Seek -> stringResource(
        Res.string.player_mobile_gesture_tutorial_seek_title,
    ) to stringResource(Res.string.player_mobile_gesture_tutorial_seek_description)

    GestureTutorialStep.Vertical -> stringResource(
        Res.string.player_mobile_gesture_tutorial_vertical_title,
    ) to stringResource(Res.string.player_mobile_gesture_tutorial_vertical_description)

    GestureTutorialStep.Zoom -> stringResource(
        Res.string.player_mobile_gesture_tutorial_zoom_title,
    ) to stringResource(Res.string.player_mobile_gesture_tutorial_zoom_description)

    GestureTutorialStep.Hold -> stringResource(
        Res.string.player_mobile_gesture_tutorial_hold_title,
    ) to stringResource(Res.string.player_mobile_gesture_tutorial_hold_description)
}
