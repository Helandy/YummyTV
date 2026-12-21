package su.afk.yummy.tv.feature.player.ui.common.android

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/** Тот же процесс-синглтон [PlayerVolumeController], что читает аудио-процессор в сервисе. */
@Composable
fun rememberPlayerVolumeController(): PlayerVolumeController {
    val context = LocalContext.current.applicationContext
    return remember(context) {
        org.koin.core.context.GlobalContext.get().get<PlayerVolumeController>()
    }
}
