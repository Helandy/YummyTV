package su.afk.yummy.tv.feature.home.ui.desktop.model

import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.feature.home.HomeState

internal data class HomeNotice(
    val serial: Long,
    val message: UiText,
    val undo: HomeState.Event? = null,
) {
    fun canUndo(pendingRemovalIds: Set<Int>): Boolean = when (val action = undo) {
        null -> false
        is HomeState.Event.ContinueWatchingRemoveUndone -> action.animeId in pendingRemovalIds
        else -> true
    }
}
