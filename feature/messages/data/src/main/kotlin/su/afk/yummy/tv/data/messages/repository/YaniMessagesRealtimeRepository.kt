package su.afk.yummy.tv.data.messages.repository

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.stateIn
import su.afk.yummy.tv.core.network.yani.realtime.YaniRealtimeClient
import su.afk.yummy.tv.core.network.yani.realtime.YaniSocketConnectionState
import su.afk.yummy.tv.core.utils.coroutines.di.IoApplicationScope
import su.afk.yummy.tv.data.messages.mapper.toMessageRealtimeEvent
import su.afk.yummy.tv.domain.messages.model.ChatMessage
import su.afk.yummy.tv.domain.messages.model.GLOBAL_CHAT_USER_ID
import su.afk.yummy.tv.domain.messages.model.MessageRealtimeConnectionState
import su.afk.yummy.tv.domain.messages.model.MessageRealtimeEvent
import su.afk.yummy.tv.domain.messages.repository.MessagesRealtimeRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class YaniMessagesRealtimeRepository @Inject constructor(
    private val realtimeClient: YaniRealtimeClient,
    @IoApplicationScope scope: CoroutineScope,
) : MessagesRealtimeRepository {

    override val connectionState: StateFlow<MessageRealtimeConnectionState> =
        realtimeClient.connectionState
            .map(::mapConnectionState)
            .stateIn(
                scope = scope,
                started = SharingStarted.Eagerly,
                initialValue = mapConnectionState(realtimeClient.connectionState.value),
            )

    override fun observeDialogEvents(userId: Int): Flow<MessageRealtimeEvent> {
        val rawFrames = if (userId == GLOBAL_CHAT_USER_ID) {
            realtimeClient.globalChatEvents()
        } else {
            realtimeClient.events()
        }
        val socketEvents = rawFrames
            .mapNotNull { it.toMessageRealtimeEvent() }
            .filter { it.matchesDialog(userId) }
        val reconnectEvents = realtimeClient.reconnected.map { MessageRealtimeEvent.Reconnected }
        return merge(socketEvents, reconnectEvents)
    }

    override fun observeAllDialogEvents(): Flow<MessageRealtimeEvent> {
        val socketEvents = realtimeClient.events()
            .mapNotNull { it.toMessageRealtimeEvent() }
            .filter { event ->
                when (event) {
                    is MessageRealtimeEvent.MessageReceived -> event.message.toUserId > 0
                    is MessageRealtimeEvent.MessageEdited -> event.message.toUserId > 0
                    is MessageRealtimeEvent.MessageDeleted -> event.message.toUserId > 0
                    is MessageRealtimeEvent.MessagesRead -> true
                    MessageRealtimeEvent.Reconnected -> true
                }
            }
        val reconnectEvents = realtimeClient.reconnected.map { MessageRealtimeEvent.Reconnected }
        return merge(socketEvents, reconnectEvents)
    }

    private fun MessageRealtimeEvent.matchesDialog(userId: Int): Boolean = when (this) {
        is MessageRealtimeEvent.MessageReceived -> message.belongsToDialog(userId)
        is MessageRealtimeEvent.MessageEdited -> message.belongsToDialog(userId)
        is MessageRealtimeEvent.MessageDeleted -> message.belongsToDialog(userId)
        is MessageRealtimeEvent.MessagesRead -> userId > 0 && peerUserId == userId
        MessageRealtimeEvent.Reconnected -> true
    }

    private fun ChatMessage.belongsToDialog(userId: Int): Boolean =
        if (userId == GLOBAL_CHAT_USER_ID) {
            toUserId <= 0
        } else {
            toUserId > 0 && (fromUserId == userId || toUserId == userId)
        }

    private fun mapConnectionState(state: YaniSocketConnectionState): MessageRealtimeConnectionState =
        if (state == YaniSocketConnectionState.CONNECTED) {
            MessageRealtimeConnectionState.CONNECTED
        } else {
            MessageRealtimeConnectionState.DISCONNECTED
        }
}
