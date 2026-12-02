package su.afk.yummy.tv.core.network.yani.realtime

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Общий WebSocket-клиент YummyAnime (`wss://socket{1..3}.{yani.tv,yummyani.me}/socket`).
 *
 * Соединение поднимается по требованию (пока есть хотя бы один подписчик на [events] или
 * [globalChatEvents]) и автоматически закрывается после короткой паузы без подписчиков.
 */
interface YaniRealtimeClient {
    val connectionState: StateFlow<YaniSocketConnectionState>

    /** Сигнал повторного успешного подключения после обрыва в активной сессии. */
    val reconnected: SharedFlow<Unit>

    /** Поток всех входящих фреймов после подписки `subscribe-events`. */
    fun events(): Flow<YaniSocketFrame>

    /** Поток входящих фреймов с дополнительной подпиской `chat-subscribe` для общего чата. */
    fun globalChatEvents(): Flow<YaniSocketFrame>
}
