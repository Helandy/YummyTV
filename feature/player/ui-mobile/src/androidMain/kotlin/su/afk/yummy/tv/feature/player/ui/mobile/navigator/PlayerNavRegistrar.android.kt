package su.afk.yummy.tv.feature.player.ui.mobile.navigator

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.player.navigator.PlayerDestination
import su.afk.yummy.tv.feature.player.ui.mobile.activity.PlayerActivity

@Composable
internal actual fun PlayerDestinationEntry(
    dest: PlayerDestination,
    nav: INavigationManager,
) {
    val context = LocalContext.current
    LaunchedEffect(dest) {
        PlayerActivity.start(context, dest)
        if (nav.backStack.lastOrNull() is PlayerDestination) nav.back()
    }
    Box(Modifier.fillMaxSize().background(Color.Black))
}
