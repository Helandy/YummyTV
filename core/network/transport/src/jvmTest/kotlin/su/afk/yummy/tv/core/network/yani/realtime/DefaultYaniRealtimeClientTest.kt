package su.afk.yummy.tv.core.network.yani.realtime

import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import su.afk.yummy.tv.core.model.settings.YaniContentLanguage
import su.afk.yummy.tv.core.network.connectivity.NetworkConnectivityMonitor
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.api.YaniAuthPreferences
import su.afk.yummy.tv.core.testing.BaseUnitTest

@OptIn(ExperimentalCoroutinesApi::class)
class DefaultYaniRealtimeClientTest : BaseUnitTest() {

    private val tokenFlow = MutableStateFlow("secret-token")
    private val langFlow = MutableStateFlow(YaniContentLanguage.entries.first())
    private val isOnlineFlow = MutableStateFlow(true)
    private val openedSockets = mutableListOf<FakeWebSocket>()

    private fun createClient(scope: TestScope): DefaultYaniRealtimeClient {
        val authPrefs = mockk<YaniAuthPreferences> {
            every { refreshToken } returns tokenFlow
        }
        val settingsStore = mockk<YaniAccountSettingsStore> {
            every { yaniContentLanguage } returns langFlow
        }
        val connectivity = mockk<NetworkConnectivityMonitor> {
            every { isOnline } returns isOnlineFlow
        }
        return DefaultYaniRealtimeClient(
            webSocketFactory = { host, lang, token, listener ->
                FakeWebSocket(host = host, lang = lang, token = token, listener = listener).also { openedSockets += it }
            },
            config = YaniRealtimeConfig(
                pingIntervalMs = 1_000L,
                pongTimeoutMs = 500L,
                idleGraceMs = 300L,
                backoffDelayMs = { 200L },
            ),
            authPreferences = authPrefs,
            settingsStore = settingsStore,
            connectivityMonitor = connectivity,
            scope = scope.backgroundScope,
        )
    }

    @Test
    fun `connects on first subscriber subscribes events and closes after idle grace`() = runTest {
        val client = createClient(this)
        val received = mutableListOf<YaniSocketFrame>()

        val job = launch { client.events().collect { received += it } }
        runCurrent()

        assertEquals(1, openedSockets.size)
        val ws = openedSockets.single()
        assertEquals("socket1.yani.tv", ws.host)
        assertEquals("secret-token", ws.token)
        assertEquals(YaniSocketConnectionState.CONNECTING, client.connectionState.value)

        ws.simulateOpen()
        assertEquals(YaniSocketConnectionState.CONNECTED, client.connectionState.value)
        assertEquals(listOf("""{"event":"subscribe-events"}"""), ws.sent)

        ws.simulateMessage("""{"event":"new-message","message":{"id":42}}""")
        runCurrent()
        assertEquals(listOf("new-message"), received.map { it.event })

        job.cancel()
        runCurrent()
        // Still open during grace period
        assertEquals(YaniSocketConnectionState.CONNECTED, client.connectionState.value)

        advanceTimeBy(350L)
        runCurrent()
        assertEquals(YaniSocketConnectionState.DISCONNECTED, client.connectionState.value)
        assertTrue(ws.sent.contains("""{"event":"unsubscribe-events"}"""))
        assertEquals(1000, ws.closedCode)
    }

    @Test
    fun `global chat subscription sends chat-subscribe on open and unsubscribe on cancel`() = runTest {
        val client = createClient(this)

        val job = launch { client.globalChatEvents().collect {} }
        runCurrent()
        val ws = openedSockets.single()
        ws.simulateOpen()

        assertEquals(
            listOf(
                """{"event":"subscribe-events"}""",
                """{"event":"chat-subscribe","subscribe":true}""",
            ),
            ws.sent,
        )

        job.cancel()
        runCurrent()
        assertTrue(ws.sent.contains("""{"event":"chat-subscribe","subscribe":false}"""))
    }

    @Test
    fun `ping without pong cancels socket rotates host and emits reconnected`() = runTest {
        val client = createClient(this)
        val reconnected = mutableListOf<Unit>()
        val recJob = launch { client.reconnected.collect { reconnected += it } }
        val subJob = launch { client.events().collect {} }
        runCurrent()

        val first = openedSockets.single()
        first.simulateOpen()

        advanceTimeBy(1_000L)
        runCurrent()
        assertTrue(first.sent.contains("""{"event":"ping"}"""))

        // No pong arrives within 500ms -> socket cancelled and retry scheduled
        advanceTimeBy(550L)
        runCurrent()
        assertTrue(first.cancelled)
        assertEquals(YaniSocketConnectionState.DISCONNECTED, client.connectionState.value)

        // Backoff expires -> connects to second host
        advanceTimeBy(250L)
        runCurrent()
        assertEquals(2, openedSockets.size)
        val second = openedSockets[1]
        assertEquals("socket2.yani.tv", second.host)

        second.simulateOpen()
        runCurrent()
        assertEquals(1, reconnected.size)

        subJob.cancel()
        recJob.cancel()
    }

    @Test
    fun `close code 1008 stops retries until token changes`() = runTest {
        val client = createClient(this)
        val subJob = launch { client.events().collect {} }
        runCurrent()

        val first = openedSockets.single()
        first.simulateOpen()
        first.simulateClosing(1008, "unauthorized")
        runCurrent()

        assertEquals(YaniSocketConnectionState.DISCONNECTED, client.connectionState.value)
        advanceTimeBy(5_000L)
        runCurrent()
        assertEquals(1, openedSockets.size)

        // New token unlocks reconnect
        tokenFlow.value = "fresh-token"
        runCurrent()
        assertEquals(2, openedSockets.size)
        assertEquals("fresh-token", openedSockets[1].token)

        subJob.cancel()
    }

    private class FakeWebSocket(
        val host: String,
        val lang: String,
        val token: String,
        private val listener: WebSocketListener,
    ) : WebSocket {
        val sent = mutableListOf<String>()
        var closedCode: Int? = null
        var cancelled: Boolean = false

        fun simulateOpen() {
            val response = Response.Builder()
                .request(request())
                .protocol(Protocol.HTTP_1_1)
                .code(101)
                .message("Switching Protocols")
                .build()
            listener.onOpen(this, response)
        }

        fun simulateMessage(text: String) = listener.onMessage(this, text)

        fun simulateClosing(
            code: Int,
            reason: String,
        ) {
            listener.onClosing(this, code, reason)
            listener.onClosed(this, code, reason)
        }

        override fun request(): Request = Request.Builder().url("https://socket1.yani.tv/socket").build()
        override fun queueSize(): Long = 0L
        override fun send(text: String): Boolean {
            sent += text
            return true
        }

        override fun send(bytes: ByteString): Boolean = true
        override fun close(
            code: Int,
            reason: String?,
        ): Boolean {
            closedCode = code
            return true
        }

        override fun cancel() {
            cancelled = true
        }
    }
}
