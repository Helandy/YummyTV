package su.afk.yummy.tv.feature.player.desktop.engine

import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.NativeLibrary
import com.sun.jna.Platform
import com.sun.jna.Pointer
import com.sun.jna.StringArray

internal interface Mpv : Library {
    fun mpv_create(): Pointer?
    fun mpv_set_option_string(handle: Pointer, name: String, value: String): Int
    fun mpv_initialize(handle: Pointer): Int
    fun mpv_command(handle: Pointer, args: StringArray): Int
    fun mpv_get_property_string(handle: Pointer, name: String): Pointer?
    fun mpv_free(data: Pointer)
    fun mpv_wait_event(handle: Pointer, timeout: Double): Pointer
    fun mpv_terminate_destroy(handle: Pointer)

    companion object {
        // Учитываем обе архитектуры Homebrew и имена DLL разных сборок mpv.
        fun load(): Mpv {
            NativeLibrary.addSearchPath("mpv", "/opt/homebrew/lib")
            NativeLibrary.addSearchPath("mpv", "/usr/local/lib")
            val names = if (Platform.isWindows()) listOf("libmpv-2", "mpv-2", "mpv") else listOf("mpv")
            for (name in names) {
                try {
                    return Native.load(name, Mpv::class.java, mapOf(Library.OPTION_STRING_ENCODING to "UTF-8"))
                } catch (_: UnsatisfiedLinkError) {
                    continue
                }
            }
            throw UnsatisfiedLinkError("libmpv")
        }
    }
}
