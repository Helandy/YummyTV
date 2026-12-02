package su.afk.yummy.tv.domain.messages.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import su.afk.yummy.tv.domain.messages.model.MessageRealtimeConnectionState
import su.afk.yummy.tv.domain.messages.model.MessageRealtimeEvent

interface MessagesRealtimeRepository {
    val connectionState: StateFlow<MessageRealtimeConnectionState>
    fun observeDialogEvents(userId: Int): Flow<MessageRealtimeEvent>
    fun observeAllDialogEvents(): Flow<MessageRealtimeEvent>
}
