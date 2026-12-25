package su.afk.yummy.tv.feature.player.ui.common.android

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/** Тот же синглтон [PlayerQualitySignals], в который пишет ExoPlayer сервиса. */
@Composable
fun rememberPlayerQualitySignals(): PlayerQualitySignals {
    val context = LocalContext.current.applicationContext
    return remember(context) {
        org.koin.core.context.GlobalContext.get().get<PlayerQualitySignals>()
    }
}
