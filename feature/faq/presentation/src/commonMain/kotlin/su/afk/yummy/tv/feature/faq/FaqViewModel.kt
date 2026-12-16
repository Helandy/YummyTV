package su.afk.yummy.tv.feature.faq

import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.mvi.BaseViewModel

class FaqViewModel(
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val back: () -> Unit,
) : BaseViewModel<FaqState.State, FaqState.Event, FaqState.Effect>() {
    override fun createInitialState() = FaqState.State

    override fun onEvent(event: FaqState.Event) {
        when (event) {
            FaqState.Event.BackSelected -> back()
        }
    }
}
