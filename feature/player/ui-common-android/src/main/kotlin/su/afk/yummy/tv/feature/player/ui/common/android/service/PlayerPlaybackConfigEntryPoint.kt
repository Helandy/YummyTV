package su.afk.yummy.tv.feature.player.ui.common.android.service

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
fun rememberPlayerPlaybackConfig(): PlayerPlaybackConfig {
    val context = LocalContext.current.applicationContext
    return remember(context) {
        org.koin.core.context.GlobalContext.get().get<PlayerPlaybackConfig>()
    }
}
