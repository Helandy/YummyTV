package su.afk.yummy.tv.feature.account.chooser

import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.core.preferences.settings.AppLifecycleSettingsStore
import su.afk.yummy.tv.domain.account.usecase.GetAccountSessionUseCase
import su.afk.yummy.tv.domain.account.usecase.GetSavedAccountsUseCase
import su.afk.yummy.tv.domain.account.usecase.ObserveAccountSessionUseCase
import su.afk.yummy.tv.domain.account.usecase.RemoveSavedAccountUseCase
import su.afk.yummy.tv.domain.account.usecase.SelectSavedAccountUseCase
import su.afk.yummy.tv.feature.account.chooser.AccountChooserState.Event
import su.afk.yummy.tv.feature.account.chooser.AccountChooserState.State.Phase
import javax.inject.Inject

@HiltViewModel
class AccountChooserViewModel @Inject constructor(
    private val getSavedAccounts: GetSavedAccountsUseCase,
    private val getSession: GetAccountSessionUseCase,
    private val observeSession: ObserveAccountSessionUseCase,
    private val selectAccount: SelectSavedAccountUseCase,
    private val removeAccount: RemoveSavedAccountUseCase,
    private val lifecycleSettings: AppLifecycleSettingsStore,
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
) : BaseViewModel<AccountChooserState.State, Event, AccountChooserState.Effect>() {

    override fun createInitialState() = AccountChooserState.State()

    private var started = false
    private var isTelevision = false

    private fun start(isTelevision: Boolean) {
        if (started) return
        started = true
        this.isTelevision = isTelevision
        viewModelScope.launch {
            val showOnStart = isTelevision && lifecycleSettings.tvViewerPickerOnStart.first()
            loadAccounts(openChooser = false, coldStart = showOnStart)
            observeSession().collect { session ->
                if (currentState.phase == Phase.OPEN && currentState.activeUserId != session.userId) {
                    loadAccounts(openChooser = !session.isAuthorized)
                }
            }
        }
    }

    override fun onEvent(event: Event) {
        if (currentState.busy) return
        when (event) {
            is Event.Start -> start(event.isTelevision)
            Event.OpenChooser -> viewModelScope.launch { loadAccounts(openChooser = true) }
            Event.AddAccount -> setState { copy(phase = Phase.SIGN_IN, failed = false, errorDetails = null, rejectedUserId = null) }
            Event.SignInCompleted -> viewModelScope.launch { loadAccounts(openChooser = false) }
            Event.DismissChooser -> setState {
                copy(
                    phase = Phase.OPEN,
                    failed = false,
                    errorDetails = null,
                    rejectedUserId = null,
                )
            }

            Event.Back -> setState {
                copy(
                    phase = if (phase == Phase.SIGN_IN && accounts.isNotEmpty()) Phase.CHOOSE else Phase.OPEN,
                    failed = false,
                    errorDetails = null,
                    rejectedUserId = null,
                )
            }

            is Event.Select -> viewModelScope.launch {
                setState { copy(busy = true, failed = false, errorDetails = null) }
                runSuspendCatching { selectAccount(event.userId) }.onSuccess { selected ->
                    if (!selected) {
                        setState { copy(phase = Phase.SIGN_IN, busy = false, rejectedUserId = event.userId) }
                    } else {
                        loadAccounts(openChooser = false)
                    }
                }
                    .onFailure { error ->
                        setState { copy(busy = false, failed = true, errorDetails = formatError(error)) }
                    }
            }

            is Event.RemoveAccount -> viewModelScope.launch {
                setState { copy(busy = true, failed = false, errorDetails = null, rejectedUserId = null) }
                runSuspendCatching { removeAccount(event.userId) }
                    .onSuccess { loadAccounts(openChooser = true) }
                    .onFailure { error ->
                        setState { copy(busy = false, failed = true, errorDetails = formatError(error)) }
                    }
            }
        }
    }

    private suspend fun loadAccounts(openChooser: Boolean, coldStart: Boolean = false) {
        setState { copy(busy = true, failed = false, errorDetails = null) }
        runSuspendCatching {
            val accounts = getSavedAccounts()
            val active = getSession().userId
            val showStartupHint = openChooser && isTelevision && !lifecycleSettings.tvViewerPickerOnStart.first()
            val showChooser = accounts.isNotEmpty() &&
                (openChooser || active == 0 || (coldStart && accounts.size > 1))
            setState {
                copy(
                    accounts = accounts,
                    showTvStartupPickerHint = showStartupHint,
                    activeUserId = active,
                    phase = if (showChooser) Phase.CHOOSE else Phase.OPEN,
                    busy = false,
                )
            }
        }.onFailure { error ->
            setState { copy(phase = Phase.CHOOSE, busy = false, failed = true, errorDetails = formatError(error)) }
        }
    }

    private fun formatError(error: Throwable): String {
        val parsed = errorHandler.parse(error)
        val details = error.message?.takeIf { it.isNotBlank() } ?: parsed.message
        val type = error::class.simpleName
        return if (type.isNullOrBlank()) details else "$details ($type)"
    }
}
