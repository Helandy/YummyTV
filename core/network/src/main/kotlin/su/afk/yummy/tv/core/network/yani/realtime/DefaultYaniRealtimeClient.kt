package su.afk.yummy.tv.core.network.yani.realtime

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import su.afk.yummy.tv.core.network.connectivity.NetworkConnectivityMonitor
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.api.YaniAuthPreferences
import su.afk.yummy.tv.core.utils.coroutines.di.IoApplicationScope
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Управляет жизненным циклом общего WebSocket-соединения YummyAnime.
 *
 * - Подключается по требованию (пока есть хотя бы один коллектор [events] или [globalChatEvents]).
 * - После ухода последнего подписчика ждёт [YaniRealtimeConfig.idleGraceMs], чтобы переход
 *   между экранами или поворот не разрывали соединение, затем отправляет `unsubscribe-events` и закрывает сокет.
 * - При обрывах переключает зеркала [YaniSocketProtocol.HOSTS] с экспоненциальным backoff;
 *   при коде `1008` (отклонённый токен) останавливает попытки до смены `refreshToken`.
 * - Восстановление сети (`isOnline`) сбрасывает паузу backoff и сразу инициирует переподключение.
 */
@Singleton
internal class DefaultYaniRealtimeClient @Inject constructor(
    private val webSocketFactory: YaniWebSocketFactory,
    private val config: YaniRealtimeConfig,
    private val authPreferences: YaniAuthPreferences,
    private val settingsStore: YaniAccountSettingsStore,
    private val connectivityMonitor: NetworkConnectivityMonitor,
    @IoApplicationScope private val scope: CoroutineScope,
) : YaniRealtimeClient {

    private val lock = Any()
    private val heartbeat = YaniSocketHeartbeat(scope)

    private val mutableConnectionState = MutableStateFlow(YaniSocketConnectionState.DISCONNECTED)
    override val connectionState: StateFlow<YaniSocketConnectionState> = mutableConnectionState.asStateFlow()

    private val mutableFrames = MutableSharedFlow<YaniSocketFrame>(extraBufferCapacity = FRAMES_BUFFER_CAPACITY)
    private val mutableReconnected = MutableSharedFlow<Unit>(extraBufferCapacity = RECONNECT_BUFFER_CAPACITY)
    override val reconnected: SharedFlow<Unit> = mutableReconnected.asSharedFlow()

    private var activeSocket: WebSocket? = null
    private var socketToken: String = ""

    // Токен, отвергнутый сервером с кодом 1008 — не ретраимся с ним, пока пользователь не переавторизуется.
    private var deniedToken: String = ""
    private var latestToken: String? = null
    private var hostIndex: Int = 0
    private var attempt: Int = 0
    private var subscriberCount: Int = 0
    private var globalChatCount: Int = 0

    // Ставится в true при обрыве уже установленного соединения, чтобы после реконнекта сделать REST catch-up.
    private var wasDisconnectedAfterConnect: Boolean = false

    private var connectJob: Job? = null
    private var retryJob: Job? = null
    private var idleCloseJob: Job? = null

    init {
        scope.launch {
            authPreferences.refreshToken
                .distinctUntilChanged()
                .collect(::onTokenChanged)
        }
        scope.launch {
            connectivityMonitor.isOnline
                .collect { online -> if (online) onNetworkRestored() }
        }
    }

    /** Подписывает коллектор на общие события сокета, поднимая соединение при первом подписчике. */
    override fun events(): Flow<YaniSocketFrame> = flow {
        acquireSubscriber()
        try {
            mutableFrames.collect { emit(it) }
        } finally {
            releaseSubscriber()
        }
    }

    /** Подписывает коллектор на события с дополнительным `chat-subscribe` для общего чата. */
    override fun globalChatEvents(): Flow<YaniSocketFrame> = flow {
        acquireGlobalChat()
        try {
            events().collect { emit(it) }
        } finally {
            releaseGlobalChat()
        }
    }

    // --- Подсчёт подписчиков и отложенное закрытие ---

    /** Увеличивает счётчик активных подписчиков, отменяет отложенное закрытие и запускает подключение. */
    private fun acquireSubscriber() {
        val shouldConnect = synchronized(lock) {
            subscriberCount += 1
            idleCloseJob?.cancel()
            idleCloseJob = null
            activeSocket == null && retryJob?.isActive != true && connectJob?.isActive != true
        }
        if (shouldConnect) launchConnect()
    }

    /** Уменьшает счётчик подписчиков и планирует закрытие сокета по истечении grace period. */
    private fun releaseSubscriber() {
        synchronized(lock) {
            subscriberCount = (subscriberCount - 1).coerceAtLeast(0)
            if (subscriberCount == 0 && idleCloseJob?.isActive != true) {
                idleCloseJob = scope.launch {
                    delay(config.idleGraceMs)
                    closeIfIdle()
                }
            }
        }
    }

    /** Регистрирует слушателя общего чата и при активном сокете сразу отправляет `chat-subscribe: true`. */
    private fun acquireGlobalChat() {
        // Если сокет ещё не открыт, команда уйдёт автоматически в handleOpen.
        val socketToNotify = synchronized(lock) {
            globalChatCount += 1
            if (globalChatCount == 1 && mutableConnectionState.value == YaniSocketConnectionState.CONNECTED) {
                activeSocket
            } else {
                null
            }
        }
        socketToNotify?.send(YaniSocketProtocol.FRAME_CHAT_SUBSCRIBE)
    }

    /** Снимает слушателя общего чата и при уходе последнего отправляет `chat-subscribe: false`. */
    private fun releaseGlobalChat() {
        val socketToNotify = synchronized(lock) {
            globalChatCount = (globalChatCount - 1).coerceAtLeast(0)
            if (globalChatCount == 0 && mutableConnectionState.value == YaniSocketConnectionState.CONNECTED) {
                activeSocket
            } else {
                null
            }
        }
        socketToNotify?.send(YaniSocketProtocol.FRAME_CHAT_UNSUBSCRIBE)
    }

    /** Корректно закрывает соединение, если за время grace period не появились новые подписчики. */
    private fun closeIfIdle() {
        val socketToClose = synchronized(lock) {
            if (subscriberCount > 0) return
            idleCloseJob = null
            wasDisconnectedAfterConnect = false
            attempt = 0
            clearConnectionLocked()
        }
        socketToClose?.let { socket ->
            runCatching { socket.send(YaniSocketProtocol.FRAME_UNSUBSCRIBE_EVENTS) }
            runCatching { socket.close(YaniSocketProtocol.CLOSE_NORMAL, "idle") }
        }
    }

    // --- Реакция на смену токена и сети ---

    /** Закрывает сокет при выходе из аккаунта или переподключается с новым токеном после переавторизации. */
    private fun onTokenChanged(token: String) {
        val trimmed = token.trim()
        val socketToClose: WebSocket?
        val shouldReconnect: Boolean
        synchronized(lock) {
            latestToken = trimmed
            when {
                trimmed.isBlank() -> {
                    deniedToken = ""
                    attempt = 0
                    wasDisconnectedAfterConnect = false
                    socketToClose = clearConnectionLocked()
                    shouldReconnect = false
                }

                trimmed != socketToken -> {
                    deniedToken = ""
                    attempt = 0
                    wasDisconnectedAfterConnect = false
                    socketToClose = clearConnectionLocked()
                    shouldReconnect = subscriberCount > 0
                }

                else -> {
                    socketToClose = null
                    shouldReconnect = false
                }
            }
        }
        socketToClose?.let { runCatching { it.close(YaniSocketProtocol.CLOSE_NORMAL, "token_changed") } }
        if (shouldReconnect) launchConnect()
    }

    /** При появлении сети сбрасывает таймер backoff и сразу пробует восстановить соединение. */
    private fun onNetworkRestored() {
        val shouldConnect = synchronized(lock) {
            val token = latestToken.orEmpty()
            val canRetry = subscriberCount > 0 &&
                activeSocket == null &&
                connectJob?.isActive != true &&
                (token.isBlank() || deniedToken != token)
            if (canRetry) {
                retryJob?.cancel()
                retryJob = null
                attempt = 0
            }
            canRetry
        }
        if (shouldConnect) launchConnect()
    }

    // --- Подключение, реконнект и обработка событий OkHttp ---

    /** Асинхронно читает актуальные токен и язык контента и инициирует открытие сокета. */
    private fun launchConnect() {
        synchronized(lock) {
            if (subscriberCount <= 0 || activeSocket != null || connectJob?.isActive == true) return
            connectJob = scope.launch {
                val token = synchronized(lock) { latestToken }
                    ?: runCatching { authPreferences.refreshToken.first().trim() }.getOrDefault("")
                val lang = runCatching { settingsStore.yaniContentLanguage.first().apiCode }
                    .getOrDefault(YaniSocketProtocol.DEFAULT_LANG)
                    .ifBlank { YaniSocketProtocol.DEFAULT_LANG }
                openSocket(token, lang)
            }
        }
    }

    /** Открывает WebSocket к текущему хосту-зеркалу, защищаясь от гонок с закрытием и сменой токена. */
    private fun openSocket(token: String, lang: String) {
        val host: String
        val listener: WebSocketListener
        synchronized(lock) {
            connectJob = null
            latestToken = token
            if (subscriberCount <= 0 || token.isBlank() || deniedToken == token || activeSocket != null) {
                mutableConnectionState.value = YaniSocketConnectionState.DISCONNECTED
                return
            }
            host = YaniSocketProtocol.HOSTS[hostIndex]
            socketToken = token
            mutableConnectionState.value = YaniSocketConnectionState.CONNECTING
            listener = SocketListener(token)
        }

        val socket = runCatching { webSocketFactory.open(host, lang, token, listener) }.getOrNull()
        if (socket == null) {
            synchronized(lock) {
                mutableConnectionState.value = YaniSocketConnectionState.DISCONNECTED
                scheduleRetryLocked()
            }
            return
        }

        // Пока шёл асинхронный запуск, подписчики могли уйти или токен мог смениться.
        val stale = synchronized(lock) {
            if (subscriberCount <= 0 || latestToken != token) {
                true
            } else {
                activeSocket = socket
                false
            }
        }
        if (stale) {
            runCatching { socket.close(YaniSocketProtocol.CLOSE_NORMAL, "stale") }
        }
    }

    /** После успешного handshake запускает heartbeat, восстанавливает подписки и сигналит о реконнекте. */
    private fun handleOpen(webSocket: WebSocket) {
        val shouldSubscribeChat: Boolean
        val emitReconnected: Boolean
        synchronized(lock) {
            if (activeSocket !== webSocket) return
            attempt = 0
            mutableConnectionState.value = YaniSocketConnectionState.CONNECTED
            shouldSubscribeChat = globalChatCount > 0
            emitReconnected = wasDisconnectedAfterConnect
            wasDisconnectedAfterConnect = false
        }
        heartbeat.start(
            pingIntervalMs = config.pingIntervalMs,
            pongTimeoutMs = config.pongTimeoutMs,
            onSendPing = { sendPingIfActive(webSocket) },
            onTimeout = { handleDrop(webSocket, token = socketToken, closeCode = null) },
        )
        webSocket.send(YaniSocketProtocol.FRAME_SUBSCRIBE_EVENTS)
        if (shouldSubscribeChat) {
            webSocket.send(YaniSocketProtocol.FRAME_CHAT_SUBSCRIBE)
        }
        if (emitReconnected) {
            mutableReconnected.tryEmit(Unit)
        }
    }

    /** Отправляет `ping`, пока [webSocket] остаётся текущим активным соединением. */
    private fun sendPingIfActive(webSocket: WebSocket): Boolean {
        val isActive = synchronized(lock) { activeSocket === webSocket }
        if (isActive) webSocket.send(YaniSocketProtocol.FRAME_PING)
        return isActive
    }

    /** Разбирает входящий текстовый фрейм: `pong` сбрасывает watchdog, остальные события уходят подписчикам. */
    private fun handleTextMessage(webSocket: WebSocket, text: String) {
        val isCurrent = synchronized(lock) { activeSocket === webSocket }
        if (!isCurrent) return
        when (val parsed = YaniSocketProtocol.parseFrame(text)) {
            YaniSocketProtocol.ParsedFrame.Pong -> heartbeat.onPongReceived()
            is YaniSocketProtocol.ParsedFrame.Event -> mutableFrames.tryEmit(parsed.frame)
            null -> Unit
        }
    }

    /** Обрабатывает закрытие, сетевой сбой или таймаут `pong`: фиксирует `1008` или планирует реконнект. */
    private fun handleDrop(webSocket: WebSocket, token: String, closeCode: Int?) {
        val socketToCancel = synchronized(lock) {
            if (activeSocket !== webSocket) return
            val wasConnected = mutableConnectionState.value == YaniSocketConnectionState.CONNECTED
            val old = clearConnectionLocked()
            if (wasConnected && subscriberCount > 0) {
                wasDisconnectedAfterConnect = true
            }
            if (closeCode == YaniSocketProtocol.CLOSE_TOKEN_DENIED) {
                deniedToken = token
            } else if (subscriberCount > 0) {
                scheduleRetryLocked()
            }
            old
        }
        if (closeCode == null) {
            socketToCancel?.let { runCatching { it.cancel() } }
        }
    }

    /** Переключает индекс хоста-зеркала и планирует следующую попытку подключения с backoff-задержкой. */
    private fun scheduleRetryLocked() {
        if (retryJob?.isActive == true || subscriberCount <= 0) return
        val currentAttempt = attempt
        attempt += 1
        hostIndex = (hostIndex + 1) % YaniSocketProtocol.HOSTS.size
        val waitMs = config.backoffDelayMs(currentAttempt)
        retryJob = scope.launch {
            delay(waitMs)
            synchronized(lock) { retryJob = null }
            launchConnect()
        }
    }

    /** Сбрасывает текущий сокет, таймеры и переводит состояние в [YaniSocketConnectionState.DISCONNECTED]. */
    private fun clearConnectionLocked(): WebSocket? {
        val old = activeSocket
        activeSocket = null
        connectJob?.cancel()
        connectJob = null
        retryJob?.cancel()
        retryJob = null
        heartbeat.stop()
        mutableConnectionState.value = YaniSocketConnectionState.DISCONNECTED
        return old
    }

    private inner class SocketListener(private val token: String) : WebSocketListener() {
        override fun onOpen(webSocket: WebSocket, response: Response) {
            handleOpen(webSocket)
        }

        override fun onMessage(webSocket: WebSocket, text: String) {
            handleTextMessage(webSocket, text)
        }

        override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
            webSocket.close(code, reason)
            handleDrop(webSocket, token, closeCode = code)
        }

        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
            handleDrop(webSocket, token, closeCode = code)
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
            handleDrop(webSocket, token, closeCode = null)
        }
    }

    private companion object {
        const val FRAMES_BUFFER_CAPACITY = 64
        const val RECONNECT_BUFFER_CAPACITY = 8
    }
}
