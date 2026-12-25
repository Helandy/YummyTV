package su.afk.yummy.tv.core.designsystem.mobile.layout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable

@Composable
@ReadOnlyComposable
actual fun isInListDetailPane(): Boolean = false

actual fun listPaneSceneMetadata(
    sceneKey: Any,
    detailPlaceholder: @Composable () -> Unit,
): Map<String, Any> = emptyMap()

actual fun detailPaneSceneMetadata(sceneKey: Any): Map<String, Any> = emptyMap()
