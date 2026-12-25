package su.afk.yummy.tv.feature.player.desktop.engine

import com.sun.jna.Pointer
import com.sun.jna.StringArray
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.ScheduledThreadPoolExecutor
import java.util.concurrent.TimeUnit

class DesktopPlaybackEngine internal constructor(
    private val load: () -> Mpv,
    private val fallback: Boolean = false,
    private val headless: Boolean = false,
    private val worker: ScheduledThreadPoolExecutor = ScheduledThreadPoolExecutor(1),
) : PlaybackEngine {
    constructor() : this({ Mpv.load() }, fallback = true)

    private val current = MutableStateFlow(PlaybackState())
    override val state = current.asStateFlow()
    private var polling: ScheduledFuture<*>? = null
    private val mpv by lazy { load() }
    private var vlc: VlcSession? = null
    private var handle: Pointer? = null

    init {
        worker.removeOnCancelPolicy = true
    }

    @Synchronized
    private fun startPolling() {
        if (worker.isShutdown) return
        polling = worker.scheduleWithFixedDelay({ guarded { poll() } }, 0, 200, TimeUnit.MILLISECONDS)
    }

    // Отдельный контекст на каждый поток исключает утечку заголовков в следующий сеанс.
    override fun open(url: String, headers: Map<String, String>, startSeconds: Double, sessionId: Long) = enqueue {
        release()
        current.value = PlaybackState(sessionId = sessionId)
        val media = mediaUri(url)
        val fields = headerList(headers)
        require(startSeconds.isFinite() && startSeconds >= 0)
        val h = try {
            checkNotNull(mpv.mpv_create())
        } catch (error: UnsatisfiedLinkError) {
            if (!fallback) throw error
            val session = VlcSession(headless)
            vlc = session
            session.open(media, headers, startSeconds)
            startPolling()
            return@enqueue
        }
        handle = h
        fun option(key: String, value: String) = check(mpv.mpv_set_option_string(h, key, value) >= 0)
        option("config", "no")
        option("ytdl", "no")
        option("input-default-bindings", "yes")
        option("input-vo-keyboard", "yes")
        option("hwdec", if (headless) "no" else "auto-safe")
        if (headless) {
            option("vo", "null")
            option("ao", "null")
        }
        if (fields.isNotEmpty()) option("http-header-fields", fields)
        option("start", startSeconds.toString())
        check(mpv.mpv_initialize(h) >= 0)
        command("loadfile", media)
        startPolling()
    }

    override fun togglePause() = enqueue { vlc?.pause() ?: command("cycle", "pause") }
    override fun seek(seconds: Double) = enqueue {
        if (seconds.isFinite()) vlc?.seek(seconds.coerceAtLeast(0.0)) ?: command("seek", seconds.coerceAtLeast(0.0).toString(), "absolute")
    }

    override fun setSpeed(speed: Double) = enqueue {
        if (speed.isFinite()) vlc?.speed(speed.coerceIn(0.25, 4.0)) ?: command("set", "speed", speed.coerceIn(0.25, 4.0).toString())
    }

    override fun setVolume(volume: Int) = enqueue { vlc?.volume(volume.coerceIn(0, 100)) ?: command("set", "volume", volume.coerceIn(0, 100).toString()) }
    override fun toggleFullscreen() = enqueue { vlc?.fullscreen() ?: command("cycle", "fullscreen") }
    override fun addSubtitle(url: String) = enqueue { vlc?.subtitle(mediaUri(url)) ?: command("sub-add", mediaUri(url), "select") }

    @Synchronized
    override fun close() {
        if (worker.isShutdown) return
        worker.execute { release() }
        worker.shutdown()
    }

    @Synchronized
    private fun enqueue(block: () -> Unit) {
        if (!worker.isShutdown) worker.execute { guarded(block) }
    }

    private fun guarded(block: () -> Unit) {
        try {
            block()
        } catch (_: LinkageError) {
            fail("libmpv")
        } catch (_: IllegalArgumentException) {
            fail("invalid_media")
        } catch (_: Exception) {
            fail("playback")
        }
    }

    private fun fail(code: String) {
        release()
        current.value = PlaybackState(error = code, sessionId = current.value.sessionId)
    }

    private fun release(finalState: PlaybackState? = null) {
        polling?.cancel(false)
        polling = null
        vlc?.close()
        vlc = null
        val old = handle
        handle = null
        current.value = finalState ?: PlaybackState(sessionId = current.value.sessionId)
        if (old != null) mpv.mpv_terminate_destroy(old)
    }

    private fun command(vararg args: String) {
        val h = handle ?: return
        check(mpv.mpv_command(h, StringArray(args.toList().toTypedArray(), "UTF-8")) >= 0)
    }

    // mpv_event на x64 и arm64 хранит указатель data после двух int и uint64.
    private fun poll() {
        vlc?.let {
            val state = it.poll()?.copy(sessionId = current.value.sessionId) ?: return release()
            if (state.completed) {
                val duration = state.durationSeconds.takeIf { it.isFinite() && it > 0 }
                    ?: current.value.durationSeconds
                val position = state.positionSeconds.takeIf { it.isFinite() && it > 0 }
                    ?: current.value.positionSeconds
                return release(state.copy(durationSeconds = duration, positionSeconds = position).asCompleted())
            }
            current.value = state
            return
        }
        val h = handle ?: return
        while (true) {
            val event = mpv.mpv_wait_event(h, 0.0)
            when (event.getInt(0)) {
                0 -> break
                1 -> return release() // SHUTDOWN
                7 -> { // END_FILE
                    when (event.getPointer(16)?.getInt(0)) {
                        4 -> return fail("stream") // MPV_END_FILE_REASON_ERROR
                        0 -> return release(current.value.asCompleted()) // MPV_END_FILE_REASON_EOF
                        else -> return release() // stop, quit, redirect
                    }
                }

                8 -> current.value = current.value.copy(ready = true) // FILE_LOADED
            }
        }
        if (!current.value.ready) return
        fun property(key: String): String? {
            val value = mpv.mpv_get_property_string(h, key) ?: return null
            return try {
                value.getString(0, "UTF-8")
            } finally {
                mpv.mpv_free(value)
            }
        }
        current.value = current.value.copy(
            playing = property("pause") == "no" && property("paused-for-cache") != "yes",
            positionSeconds = property("time-pos")?.toDoubleOrNull() ?: current.value.positionSeconds,
            durationSeconds = property("duration")?.toDoubleOrNull() ?: current.value.durationSeconds,
        )
    }
}
