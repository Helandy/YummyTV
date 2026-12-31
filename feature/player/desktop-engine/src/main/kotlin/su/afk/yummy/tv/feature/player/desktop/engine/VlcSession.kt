package su.afk.yummy.tv.feature.player.desktop.engine

import com.sun.jna.Library
import com.sun.jna.Pointer
import com.sun.jna.StringArray

@Suppress("ktlint:standard:function-naming", "FunctionNaming")
internal interface Vlc : Library {
    fun libvlc_video_set_format_callbacks(
        player: Pointer,
        setup: SetupFormat,
        cleanup: CleanupFormat?,
    )
    fun libvlc_video_set_callbacks(
        player: Pointer,
        lock: LockFrame,
        unlock: Pointer?,
        display: DisplayFrame,
        opaque: Pointer?,
    )
    fun libvlc_video_set_format(
        player: Pointer,
        chroma: String,
        width: Int,
        height: Int,
        pitch: Int,
    )
    fun libvlc_new(
        argc: Int,
        argv: StringArray,
    ): Pointer?
    fun libvlc_release(instance: Pointer)
    fun libvlc_media_new_location(
        instance: Pointer,
        url: String,
    ): Pointer?
    fun libvlc_media_add_option(
        media: Pointer,
        option: String,
    )
    fun libvlc_media_release(media: Pointer)
    fun libvlc_media_player_new_from_media(media: Pointer): Pointer?
    fun libvlc_media_player_release(player: Pointer)
    fun libvlc_media_player_play(player: Pointer): Int
    fun libvlc_media_player_pause(player: Pointer)
    fun libvlc_media_player_stop(player: Pointer)
    fun libvlc_media_player_get_state(player: Pointer): Int
    fun libvlc_media_player_get_time(player: Pointer): Long
    fun libvlc_media_player_get_length(player: Pointer): Long
    fun libvlc_media_player_set_time(
        player: Pointer,
        time: Long,
    )
    fun libvlc_media_player_set_rate(
        player: Pointer,
        speed: Float,
    ): Int
    fun libvlc_audio_set_volume(
        player: Pointer,
        volume: Int,
    ): Int
    fun libvlc_media_player_add_slave(
        player: Pointer,
        type: Int,
        uri: String,
        select: Byte,
    ): Int
}

internal class VlcStreamException : RuntimeException("VLC stream error")

/**
 * Сессия воспроизведения через `libvlc`.
 * При `!headless` направляет видеокадры в [VlcVideoFrameBuffer] для рендера внутри Compose.
 * При наличии HTTP-заголовков сверх `Referer`/`User-Agent` поднимает локальный [VlcHttpHeaderProxy].
 */
internal class VlcSession(
    private val headless: Boolean,
    private val frameBuffer: VlcVideoFrameBuffer? = null,
    load: () -> Vlc = VlcLibraryLocator::load,
) : AutoCloseable {
    private val vlc: Vlc = load()
    private val instance: Pointer
    private var player: Pointer? = null
    private var headerProxy: VlcHttpHeaderProxy? = null

    init {
        val args = if (headless) {
            arrayOf("--vout=dummy", "--aout=dummy", "--no-video-title-show")
        } else {
            arrayOf("--no-video-title-show", "--no-osd")
        }
        instance = checkNotNull(vlc.libvlc_new(args.size, StringArray(args)))
    }

    fun open(
        uri: String,
        headers: Map<String, String>,
        start: Double,
    ) {
        VlcHttpHeaderProxy.validateHeaders(headers)
        val useProxy = uri.startsWith("http", ignoreCase = true) && VlcHttpHeaderProxy.needsProxy(headers)
        val effectiveUri = if (useProxy) {
            val proxy = VlcHttpHeaderProxy()
            headerProxy = proxy
            proxy.register(uri, headers)
        } else {
            uri
        }

        val media = checkNotNull(vlc.libvlc_media_new_location(instance, effectiveUri))
        try {
            if (!useProxy) {
                for ((key, value) in headers) {
                    val option = when (key.lowercase()) {
                        "referer" -> "http-referrer"
                        "user-agent" -> "http-user-agent"
                        else -> continue
                    }
                    vlc.libvlc_media_add_option(media, ":$option=$value")
                }
            }
            if (start > 0) vlc.libvlc_media_add_option(media, ":start-time=$start")
            val handle = checkNotNull(vlc.libvlc_media_player_new_from_media(media))
            player = handle
            if (!headless) {
                frameBuffer?.attach(vlc, handle)
            }
            check(vlc.libvlc_media_player_play(handle) == 0)
        } finally {
            vlc.libvlc_media_release(media)
        }
    }

    fun poll(): PlaybackState? {
        val handle = checkNotNull(player)
        val state = vlc.libvlc_media_player_get_state(handle)
        if (state == STATE_STOPPED) return null // Остановка вручную — не естественное завершение.
        if (state == STATE_ERROR) throw VlcStreamException()
        return PlaybackState(
            playing = state == STATE_PLAYING,
            ready = state == STATE_PLAYING || state == STATE_PAUSED,
            positionSeconds = vlc.libvlc_media_player_get_time(handle).coerceAtLeast(0) / 1000.0,
            durationSeconds = vlc.libvlc_media_player_get_length(handle).coerceAtLeast(0) / 1000.0,
            completed = state == STATE_ENDED,
        )
    }

    fun pause() = vlc.libvlc_media_player_pause(checkNotNull(player))
    fun seek(seconds: Double) = vlc.libvlc_media_player_set_time(checkNotNull(player), (seconds * 1000).toLong())
    fun speed(rate: Double) {
        vlc.libvlc_media_player_set_rate(checkNotNull(player), rate.toFloat())
    }

    fun volume(level: Int) {
        vlc.libvlc_audio_set_volume(checkNotNull(player), level)
    }

    fun subtitle(uri: String) {
        vlc.libvlc_media_player_add_slave(checkNotNull(player), 0, uri, 1)
    }

    override fun close() {
        player?.let {
            runCatching { vlc.libvlc_media_player_stop(it) }
            runCatching { vlc.libvlc_media_player_release(it) }
        }
        player = null
        runCatching { vlc.libvlc_release(instance) }
        headerProxy?.close()
        headerProxy = null
    }

    private companion object {
        const val STATE_PLAYING = 3
        const val STATE_PAUSED = 4
        const val STATE_STOPPED = 5
        const val STATE_ENDED = 6
        const val STATE_ERROR = 7
    }
}
