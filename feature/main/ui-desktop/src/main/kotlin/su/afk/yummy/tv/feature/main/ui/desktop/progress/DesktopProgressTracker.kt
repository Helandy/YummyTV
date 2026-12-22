package su.afk.yummy.tv.feature.main.ui.desktop.progress

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import su.afk.yummy.tv.feature.player.desktop.engine.DesktopPlaybackBridge
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackEngine
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackState
import su.afk.yummy.tv.feature.player.navigator.PlayerDestination

/** Сериализует сохранение локального прогресса Desktop-плеера, привязывая сессию к аккаунту на старте. */
internal class DesktopProgressTracker(
    private val engine: PlaybackEngine,
    private val currentOwner: suspend () -> Int?,
    private val save: suspend (Int, PlayerDestination, Long, Long) -> Unit,
) : DesktopPlaybackBridge, AutoCloseable {
    private data class Session(
        val id: Long,
        val owner: Deferred<Int?>,
        val player: PlayerDestination,
        var last: PlaybackState? = null,
        var lastSaveNanos: Long = 0,
    )

    private data class Save(
        val owner: Deferred<Int?>,
        val player: PlayerDestination,
        val position: Long,
        val duration: Long,
    )

    private val mutableLink = MutableStateFlow("")
    override val currentLink: StateFlow<String> = mutableLink.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val writes = Channel<Save>(Channel.UNLIMITED)
    private val writer = scope.launch {
        for (item in writes) {
            try {
                val owner = item.owner.await() ?: continue
                save(owner, item.player, item.position, item.duration)
            } catch (e: Exception) {
                System.err.println("Desktop progress save failed: ${e.javaClass.simpleName}")
            }
        }
    }
    private val listener = scope.launch { engine.state.collect(::observe) }
    private var nextId = 0L
    private var session: Session? = null
    private var closed = false

    override fun updateLink(url: String) {
        mutableLink.value = url
    }

    override fun openRawUrl(url: String) {
        open(
            PlayerDestination(
                iframeUrl = url,
                animeTitle = "",
                episode = "",
                playerName = "",
            ),
        )
    }

    @Synchronized
    override fun open(destination: PlayerDestination, url: String, headers: Map<String, String>) {
        if (closed) return
        if (url.isBlank()) return
        mutableLink.value = if (destination.localFileUri.isNotBlank()) "" else destination.iframeUrl
        finish()
        val id = ++nextId
        if (destination.animeId > 0 && destination.episode.isNotBlank()) {
            // Читаем владельца один раз при открытии. Все записи сессии ждут этот же результат.
            val owner = scope.async(start = CoroutineStart.UNDISPATCHED) { currentOwner() }
            session = Session(id, owner, destination)
        }
        engine.open(url, headers, startSeconds = destination.resumeFromMs.coerceAtLeast(0) / 1000.0, sessionId = id)
    }

    @Synchronized
    private fun observe(state: PlaybackState) {
        val active = session ?: return
        if (state.sessionId != active.id || (!state.ready && !state.completed) || !valid(state)) return
        active.last = state
        if (state.completed) {
            enqueue(active, state)
            session = null
            return
        }
        val now = System.nanoTime()
        if (active.lastSaveNanos == 0L || now - active.lastSaveNanos >= SAVE_INTERVAL_NANOS) {
            enqueue(active, state)
            active.lastSaveNanos = now
        }
    }

    private fun valid(state: PlaybackState): Boolean =
        state.positionSeconds.isFinite() &&
            state.durationSeconds.isFinite() &&
            state.positionSeconds >= 0 &&
            (state.durationSeconds > 0 || state.completed)

    private fun enqueue(active: Session, state: PlaybackState) {
        writes.trySend(
            Save(
                active.owner,
                active.player,
                (state.positionSeconds * 1000).toLong(),
                (state.durationSeconds * 1000).toLong(),
            ),
        )
    }

    private fun finish() {
        val active = session ?: return
        val now = engine.state.value
        val last = if (now.sessionId == active.id && (now.ready || now.completed) && valid(now)) now else active.last
        if (last != null) enqueue(active, last)
        session = null
    }

    @Synchronized
    override fun close() {
        if (closed) return
        finish()
        closed = true
        listener.cancel()
        writes.close()
        runBlocking { withTimeoutOrNull(5_000) { writer.join() } }
        scope.cancel()
    }

    private companion object {
        const val SAVE_INTERVAL_NANOS = 10_000_000_000L
    }
}
