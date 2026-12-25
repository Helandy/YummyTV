package su.afk.yummy.tv.feature.main.ui.mobile.navigation

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.SceneStrategy

@Composable
internal expect fun rememberMobileListDetailSceneStrategy(
    currentDestination: NavKey?,
): SceneStrategy<NavKey>
