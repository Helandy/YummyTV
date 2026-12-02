package su.afk.yummy.tv.feature.account.chooser

import su.afk.yummy.tv.core.mvi.UiEffect
import su.afk.yummy.tv.core.mvi.UiEvent
import su.afk.yummy.tv.core.mvi.UiState
import su.afk.yummy.tv.domain.account.model.YaniAccount

class AccountChooserState {
    data class State(
        val accounts: List<YaniAccount> = emptyList(),
        val activeUserId: Int = 0,
        val phase: Phase = Phase.LOADING,
        val busy: Boolean = false,
        val failed: Boolean = false,
        val errorDetails: String? = null,
        val showTvStartupPickerHint: Boolean = false,
        val rejectedUserId: Int? = null,
    ) : UiState {
        enum class Phase { LOADING, CHOOSE, SIGN_IN, OPEN }
    }

    sealed interface Event : UiEvent {
        data class Start(val isTelevision: Boolean) : Event
        data object OpenChooser : Event
        data object AddAccount : Event
        data object SignInCompleted : Event
        data object Back : Event
        data object DismissChooser : Event
        data class Select(val userId: Int) : Event
        data class RemoveAccount(val userId: Int) : Event
    }

    sealed interface Effect : UiEffect
}
