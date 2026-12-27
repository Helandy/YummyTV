package su.afk.yummy.tv.feature.commonscreen.errorScreen

import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.model.ErrorItem
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.commonscreen.CommonScreenAnalytics

internal class ErrorViewModel(
    private val initialError: ErrorItem,
    private val analyticsParams: Map<String, String>,
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val nav: INavigationManager,
    private val analytics: CommonScreenAnalytics,
) : BaseViewModel<ErrorScreenState.State, ErrorScreenState.Event, ErrorScreenState.Effect>() {

    override fun createInitialState(): ErrorScreenState.State = ErrorScreenState.State()

    init {
        analytics.eventErrorShown(analyticsParams)
        setState { copy(error = initialError) }
    }

    override fun onEvent(event: ErrorScreenState.Event) {
        when (event) {
            ErrorScreenState.Event.Retry -> retry()
            ErrorScreenState.Event.Back -> back()
        }
    }

    private fun retry() {
        analytics.eventErrorRetry()
        val key = currentState.error?.retryKey ?: return
        retryStorage.consume(key)?.invoke()
        nav.back()
    }

    private fun back() {
        analytics.eventErrorBack()
        nav.backTwo()
    }

    override fun onCleared() {
        initialError.retryKey?.let(retryStorage::remove)
        super.onCleared()
    }
}
