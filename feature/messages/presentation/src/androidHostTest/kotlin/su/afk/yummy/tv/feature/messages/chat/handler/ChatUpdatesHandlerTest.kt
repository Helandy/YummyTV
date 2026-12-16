package su.afk.yummy.tv.feature.messages.chat.handler

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.domain.messages.model.ChatMessage
import su.afk.yummy.tv.domain.messages.model.MessageRealtimeConnectionState
import su.afk.yummy.tv.domain.messages.model.MessageRealtimeEvent
import su.afk.yummy.tv.domain.messages.repository.MessagesRealtimeRepository
import su.afk.yummy.tv.domain.messages.repository.MessagesRepository
import su.afk.yummy.tv.domain.messages.usecase.GetMessagesUseCase
import su.afk.yummy.tv.domain.messages.usecase.ObserveChatRealtimeUseCase
import su.afk.yummy.tv.domain.messages.usecase.ObserveMessagesRealtimeStateUseCase
import su.afk.yummy.tv.feature.messages.ME_ID
import su.afk.yummy.tv.feature.messages.PEER_ID
import su.afk.yummy.tv.feature.messages.chat.model.ChatRealtimeUpdate
import su.afk.yummy.tv.feature.messages.chatMessage

@OptIn(ExperimentalCoroutinesApi::class)
class ChatUpdatesHandlerTest : BaseUnitTest() {

    private val connectionState = MutableStateFlow(MessageRealtimeConnectionState.DISCONNECTED)
    private val realtimeEvents = MutableSharedFlow<MessageRealtimeEvent>()
    private val pollingSnapshots = MutableSharedFlow<List<ChatMessage>>()

    private val realtimeRepo = mockk<MessagesRealtimeRepository> {
        every { connectionState } returns this@ChatUpdatesHandlerTest.connectionState
        every { observeDialogEvents(any()) } returns realtimeEvents
    }
    private val messagesRepo = mockk<MessagesRepository>()
    private val pollingHandler = mockk<ChatPollingHandler> {
        every { updates(any()) } returns pollingSnapshots
    }

    private fun createHandler() = ChatUpdatesHandler(
        observeChatRealtime = ObserveChatRealtimeUseCase(realtimeRepo),
        observeRealtimeState = ObserveMessagesRealtimeStateUseCase(realtimeRepo),
        pollingHandler = pollingHandler,
        getMessages = GetMessagesUseCase(messagesRepo),
    )

    @Test
    fun `runs REST polling when disconnected and pauses it while connected`() = runTest {
        val collected = mutableListOf<ChatRealtimeUpdate>()
        val job = launch { createHandler().updates(PEER_ID).collect { collected += it } }
        runCurrent()

        val polled = listOf(chatMessage(1, from = PEER_ID, to = ME_ID))
        pollingSnapshots.emit(polled)
        runCurrent()
        assertEquals(listOf(ChatRealtimeUpdate.Snapshot(polled)), collected)

        // Socket connects -> REST polling stops
        connectionState.value = MessageRealtimeConnectionState.CONNECTED
        runCurrent()
        pollingSnapshots.emit(listOf(chatMessage(2, from = PEER_ID, to = ME_ID)))
        runCurrent()
        assertEquals(1, collected.size)

        // Socket event arrives immediately
        val liveMsg = chatMessage(3, from = PEER_ID, to = ME_ID)
        realtimeEvents.emit(MessageRealtimeEvent.MessageReceived(liveMsg))
        runCurrent()
        assertEquals(
            ChatRealtimeUpdate.LiveEvent(MessageRealtimeEvent.MessageReceived(liveMsg)),
            collected.last(),
        )

        job.cancel()
    }

    @Test
    fun `reconnected triggers one-shot REST catch-up`() = runTest {
        connectionState.value = MessageRealtimeConnectionState.CONNECTED
        val catchUp = listOf(chatMessage(10, from = PEER_ID, to = ME_ID))
        coEvery { messagesRepo.messages(PEER_ID, 30, 0) } returns catchUp

        val collected = mutableListOf<ChatRealtimeUpdate>()
        val job = launch { createHandler().updates(PEER_ID).collect { collected += it } }
        runCurrent()

        realtimeEvents.emit(MessageRealtimeEvent.Reconnected)
        runCurrent()

        assertEquals(listOf(ChatRealtimeUpdate.Snapshot(catchUp)), collected)
        coVerify(exactly = 1) { messagesRepo.messages(PEER_ID, 30, 0) }
        job.cancel()
    }
}
