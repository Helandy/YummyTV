package su.afk.yummy.tv.feature.messages.chat.handler

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.transform
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.domain.messages.model.MessageRealtimeConnectionState
import su.afk.yummy.tv.domain.messages.model.MessageRealtimeEvent
import su.afk.yummy.tv.domain.messages.usecase.GetMessagesUseCase
import su.afk.yummy.tv.domain.messages.usecase.ObserveChatRealtimeUseCase
import su.afk.yummy.tv.domain.messages.usecase.ObserveMessagesRealtimeStateUseCase
import su.afk.yummy.tv.feature.messages.chat.model.ChatRealtimeUpdate
import javax.inject.Inject

/**
 * Socket-first поток обновлений чата с автоматическим fallback на REST-поллинг.
 *
 * Пока WebSocket в состоянии [MessageRealtimeConnectionState.CONNECTED], периодический REST-поллинг
 * остановлен. При обрыве или отказе сокета [ChatPollingHandler] автоматически подхватывает
 * обновления каждые 5 с, а после восстановления сокета выполняется разовый REST catch-up.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatUpdatesHandler @Inject constructor(
    private val observeChatRealtime: ObserveChatRealtimeUseCase,
    private val observeRealtimeState: ObserveMessagesRealtimeStateUseCase,
    private val pollingHandler: ChatPollingHandler,
    private val getMessages: GetMessagesUseCase,
) {
    fun updates(userId: Int): Flow<ChatRealtimeUpdate> {
        val realtimeFlow = observeChatRealtime(userId).transform { event ->
            if (event is MessageRealtimeEvent.Reconnected) {
                runSuspendCatching { getMessages(userId, CATCH_UP_MESSAGES_LIMIT) }
                    .getOrNull()
                    ?.let { emit(ChatRealtimeUpdate.Snapshot(it)) }
            } else {
                emit(ChatRealtimeUpdate.LiveEvent(event))
            }
        }

        val fallbackPollingFlow = observeRealtimeState().flatMapLatest { state ->
            when (state) {
                MessageRealtimeConnectionState.CONNECTED -> emptyFlow()
                MessageRealtimeConnectionState.DISCONNECTED ->
                    pollingHandler.updates(userId).map(ChatRealtimeUpdate::Snapshot)
            }
        }

        return merge(realtimeFlow, fallbackPollingFlow)
    }

    private companion object {
        const val CATCH_UP_MESSAGES_LIMIT = 30
    }
}
