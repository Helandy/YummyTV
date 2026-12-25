package su.afk.yummy.tv.core.navigation.scene

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavMetadataKey
import androidx.navigation3.runtime.get
import androidx.navigation3.runtime.metadata
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope

private object DialogWindowKey : NavMetadataKey<Boolean>

fun dialogWindow(): Map<String, Any> = metadata {
    put(DialogWindowKey, true)
}

/** The entry owns its native window. Keep the underlying scene and its ViewModel store alive. */
class DialogWindowSceneStrategy<T : Any> : SceneStrategy<T> {
    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
        val window = entries.lastOrNull() ?: return null
        if (entries.size < 2 || window.metadata[DialogWindowKey] != true) return null
        val content = entries.dropLast(1)
        return BottomOverlayScene(window.contentKey, window, content, content)
    }
}
