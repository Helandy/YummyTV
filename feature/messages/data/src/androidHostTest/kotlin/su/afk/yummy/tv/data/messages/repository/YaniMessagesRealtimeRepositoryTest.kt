package su.afk.yummy.tv.data.messages.repository

import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Test
import su.afk.yummy.tv.core.network.yani.YaniApiJson
import su.afk.yummy.tv.core.network.yani.realtime.YaniRealtimeClient
import su.afk.yummy.tv.core.network.yani.realtime.YaniSocketConnectionState
import su.afk.yummy.tv.core.network.yani.realtime.YaniSocketFrame
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.domain.messages.model.GLOBAL_CHAT_USER_ID
import su.afk.yummy.tv.domain.messages.model.MessageRealtimeConnectionState
import su.afk.yummy.tv.domain.messages.model.MessageRealtimeEvent

@OptIn(ExperimentalCoroutinesApi::class)
class YaniMessagesRealtimeRepositoryTest : BaseUnitTest() {

    private val connectionState = MutableStateFlow(YaniSocketConnectionState.DISCONNECTED)
    private val eventsFlow = MutableSharedFlow<YaniSocketFrame>()
    private val globalChatFlow = MutableSharedFlow<YaniSocketFrame>()
    private val reconnectedFlow = MutableSharedFlow<Unit>()

    private val client = mockk<YaniRealtimeClient> {
        every { connectionState } returns this@YaniMessagesRealtimeRepositoryTest.connectionState
        every { events() } returns eventsFlow
        every { globalChatEvents() } returns globalChatFlow
        every { reconnected } returns reconnectedFlow
    }

    private fun messageFrame(
        id: Int,
        fromId: Int,
        toId: Int,
    ): YaniSocketFrame {
        val raw = """{"event":"new-message","message":{"id":$id,"from_id":$fromId,"to_id":$toId,"text":"hi"}}"""
        return YaniSocketFrame("new-message", YaniApiJson.parseToJsonElement(raw).jsonObject)
    }

    @Test
    fun `maps socket connection state to domain connection state`() = runTest {
        val repo = YaniMessagesRealtimeRepository(client, backgroundScope)
        assertEquals(MessageRealtimeConnectionState.DISCONNECTED, repo.connectionState.value)

        connectionState.value = YaniSocketConnectionState.CONNECTING
        runCurrent()
        assertEquals(MessageRealtimeConnectionState.DISCONNECTED, repo.connectionState.value)

        connectionState.value = YaniSocketConnectionState.CONNECTED
        runCurrent()
        assertEquals(MessageRealtimeConnectionState.CONNECTED, repo.connectionState.value)
    }

    @Test
    fun `filters private dialog events and forwards reconnected`() = runTest {
        val repo = YaniMessagesRealtimeRepository(client, backgroundScope)
        val collected = mutableListOf<MessageRealtimeEvent>()
        val job = launch { repo.observeDialogEvents(userId = 20).collect { collected += it } }
        runCurrent()

        eventsFlow.emit(messageFrame(id = 1, fromId = 20, toId = 10)) // incoming from peer 20
        eventsFlow.emit(messageFrame(id = 2, fromId = 10, toId = 20)) // outgoing to peer 20
        eventsFlow.emit(messageFrame(id = 3, fromId = 99, toId = 10)) // another peer
        eventsFlow.emit(messageFrame(id = 4, fromId = 20, toId = 0)) // global chat
        reconnectedFlow.emit(Unit)
        runCurrent()

        assertEquals(3, collected.size)
        assertEquals(1, (collected[0] as MessageRealtimeEvent.MessageReceived).message.id)
        assertEquals(2, (collected[1] as MessageRealtimeEvent.MessageReceived).message.id)
        assertEquals(MessageRealtimeEvent.Reconnected, collected[2])
        job.cancel()
    }

    @Test
    fun `global chat subscribes to globalChatEvents and accepts only toId lte 0`() = runTest {
        val repo = YaniMessagesRealtimeRepository(client, backgroundScope)
        val collected = mutableListOf<MessageRealtimeEvent>()
        val job = launch { repo.observeDialogEvents(GLOBAL_CHAT_USER_ID).collect { collected += it } }
        runCurrent()

        globalChatFlow.emit(messageFrame(id = 10, fromId = 20, toId = 0))
        globalChatFlow.emit(messageFrame(id = 11, fromId = 20, toId = 5))
        runCurrent()

        assertEquals(1, collected.size)
        assertEquals(10, (collected[0] as MessageRealtimeEvent.MessageReceived).message.id)
        job.cancel()
    }
}
