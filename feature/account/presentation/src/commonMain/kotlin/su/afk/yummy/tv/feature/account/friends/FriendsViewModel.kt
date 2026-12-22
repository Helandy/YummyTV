package su.afk.yummy.tv.feature.account.friends

import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.mvi.BaseViewModel
import su.afk.yummy.tv.core.utils.paging.pagingFlow
import su.afk.yummy.tv.domain.account.usecase.GetAccountSessionUseCase
import su.afk.yummy.tv.domain.account.usecase.GetUserFriendsUseCase

private const val FRIENDS_PAGE_SIZE = 20

class FriendsViewModel internal constructor(
    private val userId: Int,
    override val errorHandler: ErrorHandler,
    override val retryStorage: RetryStorage,
    private val back: () -> Unit,
    private val openUserSearch: () -> Unit,
    private val openUserProfile: (Int) -> Unit,
    private val getUserFriends: GetUserFriendsUseCase,
    private val getAccountSession: GetAccountSessionUseCase,
    private val openMessagesDialogs: () -> Unit,
) : BaseViewModel<FriendsState.State, FriendsState.Event, FriendsState.Effect>() {

    fun interface Factory {
        fun create(userId: Int): FriendsViewModel
    }

    override fun createInitialState() = FriendsState.State(
        friends = pagingFlow(viewModelScope, pageSize = FRIENDS_PAGE_SIZE, itemKey = { it.id }) { limit, offset ->
            getUserFriends(userId, limit, offset)
        },
    )

    init {
        viewModelScope.launch {
            val session = getAccountSession()
            setState { copy(isOwnList = session.isAuthorized && session.userId == userId) }
        }
    }

    override fun onEvent(event: FriendsState.Event) {
        when (event) {
            FriendsState.Event.BackSelected -> back()
            FriendsState.Event.UserSearchSelected -> openUserSearch()
            FriendsState.Event.MessagesSelected -> if (currentState.isOwnList) openMessagesDialogs()
            is FriendsState.Event.FriendSelected ->
                if (event.userId > 0) openUserProfile(event.userId)
        }
    }
}
