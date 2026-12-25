package su.afk.yummy.tv.feature.player.ui.common.android

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/** Процесс-синглтон [PlayerBrightnessController] с сохранённой яркостью мобильного плеера. */
@Composable
fun rememberPlayerBrightnessController(): PlayerBrightnessController {
    val context = LocalContext.current.applicationContext
    return remember(context) {
        org.koin.core.context.GlobalContext.get().get<PlayerBrightnessController>()
    }
}
