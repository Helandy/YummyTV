package su.afk.yummy.tv.feature.messages.dialogs

import androidx.paging.insertHeaderItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.utils.paging.PagedSource
import su.afk.yummy.tv.core.utils.paging.pagingSource
import su.afk.yummy.tv.domain.account.usecase.ObserveAccountSessionUseCase
import su.afk.yummy.tv.domain.messages.repository.MessagesMutationRepository
import su.afk.yummy.tv.domain.messages.model.DialogSummary
import su.afk.yummy.tv.domain.messages.model.GLOBAL_CHAT_USER_ID
import su.afk.yummy.tv.domain.messages.usecase.GetDialogsUseCase
import su.afk.yummy.tv.domain.messages.usecase.ObserveDialogsRealtimeUseCase
import su.afk.yummy.tv.feature.account.IAccountNavigator
import su.afk.yummy.tv.feature.messages.IMessagesNavigator
import su.afk.yummy.tv.feature.messages.utils.GLOBAL_CHAT_SUMMARY
import javax.inject.Inject

@OptIn(FlowPreview::class)
@HiltViewModel
class DialogsViewModel @Inject constructor(
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val nav: INavigationManager,
    private val navigator: IMessagesNavigator,
    private val accountNavigator: IAccountNavigator,
    private val observeAccountSession: ObserveAccountSessionUseCase,
    private val getDialogs: GetDialogsUseCase,
    private val observeDialogsRealtime: ObserveDialogsRealtimeUseCase,
    mutationNotifier: MessagesMutationRepository,
) : BaseViewModel<DialogsState.State, DialogsState.Event, DialogsState.Effect>() {
    private var pagedSource: PagedSource<DialogSummary>? = null
    private var realtimeJob: Job? = null
    private var isScreenStarted = false

    override fun createInitialState() = DialogsState.State()

    init {
        observeAccountSession()
            .onEach { session ->
                val shouldCreateFlow = session.isAuthorized && !currentState.isAuthorized
                setState {
                    copy(
                        isAuthResolved = true,
                        isAuthorized = session.isAuthorized,
                        dialogs = if (shouldCreateFlow) createDialogsFlow() else dialogs,
                    )
                }
                if (session.isAuthorized) {
                    if (isScreenStarted) startRealtime()
                } else {
                    stopRealtime()
                }
            }
            .launchIn(viewModelScope)
        mutationNotifier.version
            .drop(1)
            .onEach { pagedSource?.invalidate() }
            .launchIn(viewModelScope)
    }

    override fun onEvent(event: DialogsState.Event) {
        when (event) {
            DialogsState.Event.BackSelected -> nav.back()
            DialogsState.Event.LoginSelected -> nav.navigate(accountNavigator.getAccountDest())
            DialogsState.Event.ScreenStarted -> {
                isScreenStarted = true
                startRealtime()
            }

            DialogsState.Event.ScreenStopped -> {
                isScreenStarted = false
                stopRealtime()
            }

            is DialogsState.Event.DialogSelected -> if (event.userId >= 0) {
                nav.navigateDetail(navigator.chat(event.userId))
            }
        }
    }

    private fun startRealtime() {
        if (!isScreenStarted || !currentState.isAuthorized || realtimeJob?.isActive == true) return
        realtimeJob = observeDialogsRealtime()
            .debounce(REALTIME_INVALIDATE_DEBOUNCE_MS)
            .onEach { pagedSource?.invalidate() }
            .catch { /* Socket errors must not disturb already loaded dialogs. */ }
            .launchIn(viewModelScope)
    }

    private fun stopRealtime() {
        realtimeJob?.cancel()
        realtimeJob = null
    }

    private fun createDialogsFlow() =
        pagingSource(viewModelScope, pageSize = DIALOGS_PAGE_SIZE, itemKey = { it.userId }) { limit, offset ->
            // Общий чат приклеивается заголовком ниже — из страниц его убираем, иначе в списке
            // окажутся два элемента с одним ключом.
            getDialogs(limit, offset).filterNot { it.userId == GLOBAL_CHAT_USER_ID }
        }.also { pagedSource = it }.flow
            // Общий чат сервер не отдаёт в списке диалогов — закрепляем его сверху сами.
            .map { it.insertHeaderItem(item = GLOBAL_CHAT_SUMMARY) }

    private companion object {
        const val DIALOGS_PAGE_SIZE = 20
        const val REALTIME_INVALIDATE_DEBOUNCE_MS = 500L
    }
}
