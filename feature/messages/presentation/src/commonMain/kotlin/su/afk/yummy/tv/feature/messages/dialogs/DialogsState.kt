package su.afk.yummy.tv.feature.messages.dialogs

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import su.afk.yummy.tv.core.mvi.UiEffect
import su.afk.yummy.tv.core.mvi.UiEvent
import su.afk.yummy.tv.core.mvi.UiState
import su.afk.yummy.tv.domain.messages.model.DialogSummary

class DialogsState {
    data class State(
        val isAuthResolved: Boolean = false,
        val isAuthorized: Boolean = false,
        val dialogs: Flow<PagingData<DialogSummary>> = flowOf(PagingData.empty()),
    ) : UiState

    sealed interface Event : UiEvent {
        data object BackSelected : Event
        data object LoginSelected : Event
        data object ScreenStarted : Event
        data object ScreenStopped : Event
        data class DialogSelected(
            val userId: Int,
            val nickname: String = "",
            val avatarUrl: String? = null,
        ) : Event
    }

    sealed interface Effect : UiEffect
}
