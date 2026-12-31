package su.afk.yummy.tv.feature.details.sitelink

import su.afk.yummy.tv.core.mvi.UiEffect
import su.afk.yummy.tv.core.mvi.UiEvent
import su.afk.yummy.tv.core.mvi.UiState

class SiteLinkInputState {
    data class State(
        val link: String = "",
        val invalid: Boolean = false,
    ) : UiState

    sealed interface Event : UiEvent {
        data class LinkChanged(val link: String) : Event
        data object OpenSelected : Event
        data object BackSelected : Event
    }

    sealed interface Effect : UiEffect
}
