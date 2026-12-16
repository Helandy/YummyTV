package su.afk.yummy.tv.feature.account.userprofile

import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.domain.account.usecase.GetUserProfileByNicknameUseCase

class UserProfileResolverViewModel(
    private val nickname: String,
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val back: () -> Unit,
    private val openUserProfile: (Int) -> Unit,
    private val getProfile: GetUserProfileByNicknameUseCase,
) : BaseViewModel<UserProfileResolverState.State, UserProfileResolverState.Event, UserProfileResolverState.Effect>() {
    fun interface Factory {
        fun create(nickname: String): UserProfileResolverViewModel
    }

    override fun createInitialState() = UserProfileResolverState.State()

    init {
        resolve()
    }

    override fun onEvent(event: UserProfileResolverState.Event) {
        when (event) {
            UserProfileResolverState.Event.BackSelected -> back()
            UserProfileResolverState.Event.RetrySelected -> resolve()
        }
    }

    private fun resolve() = viewModelScope.launch {
        setState { copy(isLoading = true, hasError = false) }
        runSuspendCatching { getProfile(nickname) }
            .onSuccess { profile ->
                if (profile.userId > 0) openUserProfile(profile.userId)
                else setState { copy(isLoading = false, hasError = true) }
            }
            .onFailure { setState { copy(isLoading = false, hasError = true) } }
    }
}
