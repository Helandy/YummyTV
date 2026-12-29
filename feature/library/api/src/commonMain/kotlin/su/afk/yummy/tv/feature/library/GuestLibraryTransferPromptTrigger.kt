package su.afk.yummy.tv.feature.library

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** Сигнал для ручного открытия диалога переноса локальных гостевых данных в аккаунт (например, из Настроек). */
class GuestLibraryTransferPromptTrigger {
    private val mutableRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val requests: SharedFlow<Unit> = mutableRequests.asSharedFlow()

    fun requestPrompt() {
        mutableRequests.tryEmit(Unit)
    }
}
