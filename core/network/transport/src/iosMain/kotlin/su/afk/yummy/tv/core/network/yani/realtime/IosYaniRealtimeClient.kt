package su.afk.yummy.tv.core.network.yani.realtime

import io.ktor.http.encodeURLParameter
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
import platform.Foundation.NSData
import platform.Foundation.NSError
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSURL
import platform.Foundation.NSURLSession
import platform.Foundation.NSURLSessionConfiguration
import platform.Foundation.NSURLSessionTask
import platform.Foundation.NSURLSessionWebSocketCloseCode
import platform.Foundation.NSURLSessionWebSocketCloseCodeNormalClosure
import platform.Foundation.NSURLSessionWebSocketDelegateProtocol
import platform.Foundation.NSURLSessionWebSocketMessage
import platform.Foundation.NSURLSessionWebSocketTask
import platform.darwin.NSObject
import su.afk.yummy.tv.core.network.connectivity.NetworkConnectivityMonitor
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.api.YaniAuthPreferences

/**
 * Нативная iOS-реализация [YaniRealtimeClient] поверх `NSURLSessionWebSocketTask`.
 * Поддерживает подключение по требованию, idle grace, ротацию хостов с backoff,
 * heartbeat ping/pong, код 1008 (отклонённый токен) и переподключение при восстановлении сети.
 */
class IosYaniRealtimeClient(
    private val config: YaniRealtimeConfig,
    private val authPreferences: YaniAuthPreferences,
    private val settingsStore: YaniAccountSettingsStore,
    private val connectivityMonitor: NetworkConnectivityMonitor,
    private val scope: CoroutineScope,
) : YaniRealtimeClient {

    private val lock = RealtimeLock()
    private val heartbeat = YaniSocketHeartbeat(scope)

    private val mutableConnectionState = MutableStateFlow(YaniSocketConnectionState.DISCONNECTED)
    override val connectionState: StateFlow<YaniSocketConnectionState> = mutableConnectionState.asStateFlow()

    private val mutableFrames = MutableSharedFlow<YaniSocketFrame>(extraBufferCapacity = FRAMES_BUFFER_CAPACITY)
    private val mutableReconnected = MutableSharedFlow<Unit>(extraBufferCapacity = RECONNECT_BUFFER_CAPACITY)
    override val reconnected: SharedFlow<Unit> = mutableReconnected.asSharedFlow()

    private var activeTask: NSURLSessionWebSocketTask? = null
    private var activeSession: NSURLSession? = null
    private var socketToken: String = ""
    private var deniedToken: String = ""
    private var latestToken: String? = null
    private var hostIndex: Int = 0
    private var attempt: Int = 0
    private var subscriberCount: Int = 0
    private var globalChatCount: Int = 0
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

    override fun events(): Flow<YaniSocketFrame> = flow {
        acquireSubscriber()
        try {
            mutableFrames.collect { emit(it) }
        } finally {
            releaseSubscriber()
        }
    }

    override fun globalChatEvents(): Flow<YaniSocketFrame> = flow {
        acquireGlobalChat()
        try {
            events().collect { emit(it) }
        } finally {
            releaseGlobalChat()
        }
    }

    private fun acquireSubscriber() {
        val shouldConnect = lock.withLock {
            subscriberCount += 1
            idleCloseJob?.cancel()
            idleCloseJob = null
            activeTask == null && retryJob?.isActive != true && connectJob?.isActive != true
        }
        if (shouldConnect) launchConnect()
    }

    private fun releaseSubscriber() {
        lock.withLock {
            subscriberCount = (subscriberCount - 1).coerceAtLeast(0)
            if (subscriberCount == 0 && idleCloseJob?.isActive != true) {
                idleCloseJob = scope.launch {
                    delay(config.idleGraceMs)
                    closeIfIdle()
                }
            }
        }
    }

    private fun acquireGlobalChat() {
        val taskToNotify = lock.withLock {
            globalChatCount += 1
            if (globalChatCount == 1 && mutableConnectionState.value == YaniSocketConnectionState.CONNECTED) {
                activeTask
            } else {
                null
            }
        }
        taskToNotify?.sendText(YaniSocketProtocol.FRAME_CHAT_SUBSCRIBE)
    }

    private fun releaseGlobalChat() {
        val taskToNotify = lock.withLock {
            globalChatCount = (globalChatCount - 1).coerceAtLeast(0)
            if (globalChatCount == 0 && mutableConnectionState.value == YaniSocketConnectionState.CONNECTED) {
                activeTask
            } else {
                null
            }
        }
        taskToNotify?.sendText(YaniSocketProtocol.FRAME_CHAT_UNSUBSCRIBE)
    }

    private fun closeIfIdle() {
        val pair = lock.withLock {
            if (subscriberCount > 0) return@withLock null
            idleCloseJob = null
            wasDisconnectedAfterConnect = false
            attempt = 0
            clearConnectionLocked()
        } ?: return
        val (task, session) = pair
        task?.sendText(YaniSocketProtocol.FRAME_UNSUBSCRIBE_EVENTS)
        task?.cancelWithCloseCode(NSURLSessionWebSocketCloseCodeNormalClosure, reason = null)
        session?.invalidateAndCancel()
    }

    private fun onTokenChanged(token: String) {
        val trimmed = token.trim()
        var toClose: Pair<NSURLSessionWebSocketTask?, NSURLSession?>? = null
        var shouldReconnect = false
        lock.withLock {
            latestToken = trimmed
            when {
                trimmed.isBlank() -> {
                    deniedToken = ""
                    attempt = 0
                    wasDisconnectedAfterConnect = false
                    toClose = clearConnectionLocked()
                }

                trimmed != socketToken -> {
                    deniedToken = ""
                    attempt = 0
                    wasDisconnectedAfterConnect = false
                    toClose = clearConnectionLocked()
                    shouldReconnect = subscriberCount > 0
                }
            }
        }
        toClose?.let { (task, session) ->
            task?.cancelWithCloseCode(NSURLSessionWebSocketCloseCodeNormalClosure, reason = null)
            session?.invalidateAndCancel()
        }
        if (shouldReconnect) launchConnect()
    }

    private fun onNetworkRestored() {
        val shouldConnect = lock.withLock {
            val token = latestToken.orEmpty()
            val canRetry = subscriberCount > 0 &&
                activeTask == null &&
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

    private fun launchConnect() {
        lock.withLock {
            if (subscriberCount <= 0 || activeTask != null || connectJob?.isActive == true) return@withLock
            connectJob = scope.launch {
                val token = lock.withLock { latestToken }
                    ?: runCatching { authPreferences.refreshToken.first().trim() }.getOrDefault("")
                val lang = runCatching { settingsStore.yaniContentLanguage.first().apiCode }
                    .getOrDefault(YaniSocketProtocol.DEFAULT_LANG)
                    .ifBlank { YaniSocketProtocol.DEFAULT_LANG }
                openSocket(token, lang)
            }
        }
    }

    private fun openSocket(
        token: String,
        lang: String,
    ) {
        lock.withLock {
            connectJob = null
            latestToken = token
            val tokenBlocked = token.isBlank() || deniedToken == token
            if (subscriberCount <= 0 || tokenBlocked || activeTask != null) {
                mutableConnectionState.value = YaniSocketConnectionState.DISCONNECTED
                return@withLock
            }
            val host = YaniSocketProtocol.HOSTS[hostIndex]
            socketToken = token
            mutableConnectionState.value = YaniSocketConnectionState.CONNECTING
            val encodedLang = lang.encodeURLParameter()
            val encodedToken = token.encodeURLParameter()
            val urlStr = "wss://$host/socket?accept=application/json&lang=$encodedLang&token=$encodedToken"
            val nsUrl = NSURL.URLWithString(urlStr)
            if (nsUrl == null) {
                mutableConnectionState.value = YaniSocketConnectionState.DISCONNECTED
                scheduleRetryLocked()
                return@withLock
            }
            val delegate = SocketDelegate(token)
            val session = NSURLSession.sessionWithConfiguration(
                configuration = NSURLSessionConfiguration.defaultSessionConfiguration,
                delegate = delegate,
                delegateQueue = NSOperationQueue(),
            )
            val task = session.webSocketTaskWithURL(nsUrl)
            activeSession = session
            activeTask = task
            task.resume()
        }
    }

    private fun handleOpen(task: NSURLSessionWebSocketTask) {
        var shouldSubscribeChat = false
        var emitReconnected = false
        val isCurrent = lock.withLock {
            if (activeTask !== task) return@withLock false
            attempt = 0
            mutableConnectionState.value = YaniSocketConnectionState.CONNECTED
            shouldSubscribeChat = globalChatCount > 0
            emitReconnected = wasDisconnectedAfterConnect
            wasDisconnectedAfterConnect = false
            true
        }
        if (!isCurrent) return
        heartbeat.start(
            pingIntervalMs = config.pingIntervalMs,
            pongTimeoutMs = config.pongTimeoutMs,
            onSendPing = { sendPingIfActive(task) },
            onTimeout = { handleDrop(task, token = socketToken, closeCode = null) },
        )
        task.sendText(YaniSocketProtocol.FRAME_SUBSCRIBE_EVENTS)
        if (shouldSubscribeChat) {
            task.sendText(YaniSocketProtocol.FRAME_CHAT_SUBSCRIBE)
        }
        if (emitReconnected) {
            mutableReconnected.tryEmit(Unit)
        }
        receiveNext(task, socketToken)
    }

    private fun receiveNext(
        task: NSURLSessionWebSocketTask,
        token: String,
    ) {
        task.receiveMessageWithCompletionHandler { message, error ->
            if (error != null) {
                handleDrop(task, token, closeCode = null)
                return@receiveMessageWithCompletionHandler
            }
            val text = message?.string
            if (text != null) {
                handleTextMessage(task, text)
            }
            val stillActive = lock.withLock { activeTask === task }
            if (stillActive) {
                receiveNext(task, token)
            }
        }
    }

    private fun sendPingIfActive(task: NSURLSessionWebSocketTask): Boolean {
        val isActive = lock.withLock { activeTask === task }
        if (isActive) task.sendText(YaniSocketProtocol.FRAME_PING)
        return isActive
    }

    private fun handleTextMessage(
        task: NSURLSessionWebSocketTask,
        text: String,
    ) {
        val isCurrent = lock.withLock { activeTask === task }
        if (!isCurrent) return
        when (val parsed = YaniSocketProtocol.parseFrame(text)) {
            YaniSocketProtocol.ParsedFrame.Pong -> heartbeat.onPongReceived()
            is YaniSocketProtocol.ParsedFrame.Event -> mutableFrames.tryEmit(parsed.frame)
            null -> Unit
        }
    }

    private fun handleDrop(
        task: NSURLSessionWebSocketTask,
        token: String,
        closeCode: Int?,
    ) {
        val old = lock.withLock {
            if (activeTask !== task) return@withLock null
            val wasConnected = mutableConnectionState.value == YaniSocketConnectionState.CONNECTED
            val cleared = clearConnectionLocked()
            if (wasConnected && subscriberCount > 0) {
                wasDisconnectedAfterConnect = true
            }
            if (closeCode == YaniSocketProtocol.CLOSE_TOKEN_DENIED) {
                deniedToken = token
            } else if (subscriberCount > 0) {
                scheduleRetryLocked()
            }
            cleared
        } ?: return
        old.first?.cancel()
        old.second?.invalidateAndCancel()
    }

    private fun scheduleRetryLocked() {
        if (retryJob?.isActive == true || subscriberCount <= 0) return
        val currentAttempt = attempt
        attempt += 1
        hostIndex = (hostIndex + 1) % YaniSocketProtocol.HOSTS.size
        val waitMs = config.backoffDelayMs(currentAttempt)
        retryJob = scope.launch {
            delay(waitMs)
            lock.withLock { retryJob = null }
            launchConnect()
        }
    }

    private fun clearConnectionLocked(): Pair<NSURLSessionWebSocketTask?, NSURLSession?> {
        val oldTask = activeTask
        val oldSession = activeSession
        activeTask = null
        activeSession = null
        connectJob?.cancel()
        connectJob = null
        retryJob?.cancel()
        retryJob = null
        heartbeat.stop()
        mutableConnectionState.value = YaniSocketConnectionState.DISCONNECTED
        return oldTask to oldSession
    }

    private fun NSURLSessionWebSocketTask.sendText(text: String) {
        sendMessage(NSURLSessionWebSocketMessage(string = text)) { _ -> }
    }

    private inner class SocketDelegate(private val token: String) :
        NSObject(),
        NSURLSessionWebSocketDelegateProtocol {

        override fun URLSession(
            session: NSURLSession,
            webSocketTask: NSURLSessionWebSocketTask,
            didOpenWithProtocol: String?,
        ) {
            handleOpen(webSocketTask)
        }

        override fun URLSession(
            session: NSURLSession,
            webSocketTask: NSURLSessionWebSocketTask,
            didCloseWithCode: NSURLSessionWebSocketCloseCode,
            reason: NSData?,
        ) {
            handleDrop(webSocketTask, token, closeCode = didCloseWithCode.toInt())
        }

        override fun URLSession(
            session: NSURLSession,
            task: NSURLSessionTask,
            didCompleteWithError: NSError?,
        ) {
            val wsTask = task as? NSURLSessionWebSocketTask ?: return
            handleDrop(wsTask, token, closeCode = null)
        }
    }

    private companion object {
        const val FRAMES_BUFFER_CAPACITY = 64
        const val RECONNECT_BUFFER_CAPACITY = 8
    }
}
