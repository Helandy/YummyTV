package su.afk.yummy.tv.feature.main.desktop.progress

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import su.afk.yummy.tv.feature.main.desktop.navigation.DesktopNavKey
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackEngine
import su.afk.yummy.tv.feature.player.desktop.engine.PlaybackState

/** Serializes local saves, binding each playback to the account captured at its start. */
internal class DesktopProgressTracker(
    private val engine: PlaybackEngine,
    private val currentOwner: () -> Int?,
    private val save: suspend (Int, DesktopNavKey.Player, Long, Long) -> Unit,
) : AutoCloseable {
    private data class Session(
        val id: Long,
        val owner: Int,
        val player: DesktopNavKey.Player,
        var last: PlaybackState? = null,
        var lastSaveNanos: Long = 0,
    )
    private data class Save(val owner: Int, val player: DesktopNavKey.Player, val position: Long, val duration: Long)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val writes = Channel<Save>(Channel.UNLIMITED)
    private val writer = scope.launch {
        for (item in writes) {
            try {
                save(item.owner, item.player, item.position, item.duration)
            } catch (e: Exception) {
                System.err.println("Desktop progress save failed: ${e.javaClass.simpleName}")
            }
        }
    }
    private val listener = scope.launch { engine.state.collect(::observe) }
    private var nextId = 0L
    private var session: Session? = null
    private var closed = false

    @Synchronized
    fun open(player: DesktopNavKey.Player) {
        if (closed) return
        finish()
        val id = ++nextId
        if (player.animeId > 0 && player.episode.isNotBlank() && player.streamUrl.isNotBlank()) {
            currentOwner()?.let { session = Session(id, it, player) }
        }
        engine.open(player.streamUrl, startSeconds = player.resumeFromMs.coerceAtLeast(0) / 1000.0, sessionId = id)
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

    private fun valid(state: PlaybackState): Boolean = state.positionSeconds.isFinite() &&
        state.durationSeconds.isFinite() && state.positionSeconds >= 0 &&
        (state.durationSeconds > 0 || state.completed)

    private fun enqueue(active: Session, state: PlaybackState) {
        writes.trySend(Save(active.owner, active.player, (state.positionSeconds * 1000).toLong(), (state.durationSeconds * 1000).toLong()))
    }

    /** Called under this monitor before opening another stream or closing. */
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
        // The graph/database stays alive until this screen has been disposed.
        runBlocking { withTimeoutOrNull(5_000) { writer.join() } }
        scope.cancel()
    }

    private companion object { const val SAVE_INTERVAL_NANOS = 10_000_000_000L }
}
