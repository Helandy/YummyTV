package su.afk.yummy.tv.feature.player.desktop.engine

import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.NativeLibrary
import com.sun.jna.Pointer
import com.sun.jna.StringArray

internal interface Vlc : Library {
    fun libvlc_video_set_callbacks(player: Pointer, lock: LockFrame, unlock: Pointer?, display: DisplayFrame, opaque: Pointer?)
    fun libvlc_video_set_format(player: Pointer, chroma: String, width: Int, height: Int, pitch: Int)
    fun libvlc_new(argc: Int, argv: StringArray): Pointer?
    fun libvlc_release(instance: Pointer)
    fun libvlc_media_new_location(instance: Pointer, url: String): Pointer?
    fun libvlc_media_add_option(media: Pointer, option: String)
    fun libvlc_media_release(media: Pointer)
    fun libvlc_media_player_new_from_media(media: Pointer): Pointer?
    fun libvlc_media_player_release(player: Pointer)
    fun libvlc_media_player_play(player: Pointer): Int
    fun libvlc_media_player_pause(player: Pointer)
    fun libvlc_media_player_stop(player: Pointer)
    fun libvlc_media_player_get_state(player: Pointer): Int
    fun libvlc_media_player_get_time(player: Pointer): Long
    fun libvlc_media_player_get_length(player: Pointer): Long
    fun libvlc_media_player_set_time(player: Pointer, time: Long)
    fun libvlc_media_player_set_rate(player: Pointer, speed: Float): Int
    fun libvlc_audio_set_volume(player: Pointer, volume: Int): Int
    fun libvlc_toggle_fullscreen(player: Pointer)
    fun libvlc_media_player_add_slave(player: Pointer, type: Int, uri: String, select: Byte): Int
}

// Резервный движок для систем с установленным VLC 3.
internal class VlcSession(headless: Boolean) : AutoCloseable {
    private val vlc: Vlc
    private val instance: Pointer
    private var player: Pointer? = null

    @Volatile
    private var dismissed = false
    private val window = if (!headless && com.sun.jna.Platform.isMac()) VlcWindow { dismissed = true } else null

    init {
        NativeLibrary.addSearchPath("vlc", "/Applications/VLC.app/Contents/MacOS/lib")
        NativeLibrary.addSearchPath("vlc", "C:\\Program Files\\VideoLAN\\VLC")
        if (com.sun.jna.Platform.isMac()) {
            val base = "/Applications/VLC.app/Contents/MacOS"
            System.load("$base/lib/libvlccore.dylib")
            NativeLibrary.getInstance("c").getFunction("setenv").invokeInt(arrayOf<Any>("VLC_PLUGIN_PATH", "$base/plugins", 0))
        }
        vlc = Native.load("vlc", Vlc::class.java, mapOf(Library.OPTION_STRING_ENCODING to "UTF-8"))
        val args = if (headless) arrayOf("--vout=dummy", "--aout=dummy") else arrayOf("--no-video-title-show")
        instance = checkNotNull(vlc.libvlc_new(args.size, StringArray(args)))
    }

    fun open(uri: String, headers: Map<String, String>, start: Double) {
        val media = checkNotNull(vlc.libvlc_media_new_location(instance, uri))
        try {
            for ((key, value) in headers) {
                val option = when (key.lowercase()) {
                    "referer" -> "http-referrer"
                    "user-agent" -> "http-user-agent"
                    else -> throw IllegalArgumentException("Unsupported VLC header")
                }
                vlc.libvlc_media_add_option(media, ":$option=$value")
            }
            if (start > 0) vlc.libvlc_media_add_option(media, ":start-time=$start")
            val handle = checkNotNull(vlc.libvlc_media_player_new_from_media(media))
            player = handle
            window?.attach(vlc, handle)
            check(vlc.libvlc_media_player_play(handle) == 0)
        } finally {
            vlc.libvlc_media_release(media)
        }
    }

    fun poll(): PlaybackState? {
        if (dismissed) return null
        val handle = checkNotNull(player)
        val state = vlc.libvlc_media_player_get_state(handle)
        if (state == 5) return null // VLC stopped; this is not natural completion.
        check(state != 7)
        return PlaybackState(
            playing = state == 3,
            ready = state == 3 || state == 4,
            positionSeconds = vlc.libvlc_media_player_get_time(handle).coerceAtLeast(0) / 1000.0,
            durationSeconds = vlc.libvlc_media_player_get_length(handle).coerceAtLeast(0) / 1000.0,
            completed = state == 6,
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

    fun fullscreen() = window?.fullscreen() ?: vlc.libvlc_toggle_fullscreen(checkNotNull(player))
    fun subtitle(uri: String) {
        vlc.libvlc_media_player_add_slave(checkNotNull(player), 0, uri, 1)
    }

    override fun close() {
        player?.let {
            vlc.libvlc_media_player_stop(it)
            vlc.libvlc_media_player_release(it)
        }
        vlc.libvlc_release(instance)
        window?.close()
    }
}
