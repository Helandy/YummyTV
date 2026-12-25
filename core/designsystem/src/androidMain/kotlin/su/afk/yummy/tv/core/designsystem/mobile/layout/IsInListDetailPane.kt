package su.afk.yummy.tv.core.designsystem.mobile.layout

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.LocalListDetailSceneScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
@ReadOnlyComposable
actual fun isInListDetailPane(): Boolean = LocalListDetailSceneScope.current != null

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
actual fun listPaneSceneMetadata(
    sceneKey: Any,
    detailPlaceholder: @Composable () -> Unit,
): Map<String, Any> = ListDetailSceneStrategy.listPane(
    sceneKey = sceneKey,
    detailPlaceholder = { detailPlaceholder() },
)

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
actual fun detailPaneSceneMetadata(sceneKey: Any): Map<String, Any> =
    ListDetailSceneStrategy.detailPane(sceneKey)
