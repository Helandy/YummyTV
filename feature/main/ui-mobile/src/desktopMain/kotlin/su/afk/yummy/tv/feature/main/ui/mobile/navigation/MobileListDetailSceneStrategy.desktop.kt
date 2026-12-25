package su.afk.yummy.tv.feature.main.ui.mobile.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SinglePaneSceneStrategy

@Composable
internal actual fun rememberMobileListDetailSceneStrategy(
    currentDestination: NavKey?,
): SceneStrategy<NavKey> = remember { SinglePaneSceneStrategy() }
