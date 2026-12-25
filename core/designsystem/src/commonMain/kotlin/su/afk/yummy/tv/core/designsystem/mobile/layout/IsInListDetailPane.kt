package su.afk.yummy.tv.core.designsystem.mobile.layout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable

/**
 * `true`, если экран сейчас нарисован панелью list-detail сцены рядом со списком. Стратегия
 * берёт сцену только при двух видимых панелях, поэтому на телефоне и при открытии детали
 * без списка под ней (диплинк, переход из другой фичи) здесь `false`. Детали прячут по нему
 * стрелку «назад»: список и так виден слева.
 */
@Composable
@ReadOnlyComposable
expect fun isInListDetailPane(): Boolean

/** Метаданные Navigation3 для list-панели list-detail сцены (на платформах без adaptive — пустая карта). */
expect fun listPaneSceneMetadata(
    sceneKey: Any,
    detailPlaceholder: @Composable () -> Unit = {},
): Map<String, Any>

/** Метаданные Navigation3 для detail-панели list-detail сцены (на платформах без adaptive — пустая карта). */
expect fun detailPaneSceneMetadata(sceneKey: Any): Map<String, Any>
