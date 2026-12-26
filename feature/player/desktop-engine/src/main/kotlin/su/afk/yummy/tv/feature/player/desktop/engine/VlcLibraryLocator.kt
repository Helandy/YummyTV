package su.afk.yummy.tv.feature.player.desktop.engine

import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.NativeLibrary
import com.sun.jna.Platform
import java.io.File

internal data class VlcInstallation(
    val libDir: File,
    val pluginsDir: File?,
    val coreLib: File?,
)

internal object VlcLibraryLocator {
    private const val RESOURCES_DIR_PROP = "compose.application.resources.dir"
    private const val CUSTOM_VLC_ENV = "YUMMY_VLC_PATH"

    fun load(): Vlc {
        val installation = resolveInstallation(
            resourcesDir = System.getProperty(RESOURCES_DIR_PROP),
            envPath = System.getenv(CUSTOM_VLC_ENV),
            isMac = Platform.isMac(),
            isWindows = Platform.isWindows(),
        )
        try {
            if (installation != null) {
                NativeLibrary.addSearchPath("vlc", installation.libDir.absolutePath)
                installation.coreLib?.let { System.load(it.absolutePath) }
                installation.pluginsDir?.let { setPluginsPath(it.absolutePath) }
            }
            return Native.load("vlc", Vlc::class.java, mapOf(Library.OPTION_STRING_ENCODING to "UTF-8"))
        } catch (error: LinkageError) {
            throw UnsatisfiedLinkError("libvlc").apply { initCause(error) }
        }
    }

    internal fun resolveInstallation(
        resourcesDir: String?,
        envPath: String?,
        isMac: Boolean,
        isWindows: Boolean,
        isDir: (File) -> Boolean = File::isDirectory,
        isFile: (File) -> Boolean = File::isFile,
    ): VlcInstallation? {
        val roots = buildList {
            resourcesDir?.takeIf { it.isNotBlank() }?.let { add(File(it, "vlc")) }
            envPath?.takeIf { it.isNotBlank() }?.let { add(File(it)) }
            when {
                isMac -> add(File("/Applications/VLC.app/Contents/MacOS"))
                isWindows -> {
                    add(File("""C:\Program Files\VideoLAN\VLC"""))
                    add(File("""C:\Program Files (x86)\VideoLAN\VLC"""))
                }
            }
        }
        for (root in roots) {
            if (!isDir(root)) continue
            val candidate = inspectRoot(root, isMac = isMac, isWindows = isWindows, isDir = isDir, isFile = isFile)
            if (candidate != null) return candidate
        }
        return null
    }

    private fun inspectRoot(
        root: File,
        isMac: Boolean,
        isWindows: Boolean,
        isDir: (File) -> Boolean,
        isFile: (File) -> Boolean,
    ): VlcInstallation? {
        val plugins = File(root, "plugins").takeIf(isDir)
        return when {
            isMac -> {
                val libDir = File(root, "lib").takeIf(isDir) ?: root
                val vlcLib = File(libDir, "libvlc.dylib")
                val coreLib = File(libDir, "libvlccore.dylib").takeIf(isFile)
                if (isFile(vlcLib)) VlcInstallation(libDir = libDir, pluginsDir = plugins, coreLib = coreLib) else null
            }

            isWindows -> {
                val libDir = if (isFile(File(root, "libvlc.dll"))) root else File(root, "lib")
                val vlcLib = File(libDir, "libvlc.dll")
                val coreLib = File(libDir, "libvlccore.dll").takeIf(isFile)
                if (isFile(vlcLib)) VlcInstallation(libDir = libDir, pluginsDir = plugins, coreLib = coreLib) else null
            }

            else -> {
                val libDir = File(root, "lib").takeIf(isDir) ?: root
                val hasSo = isFile(File(libDir, "libvlc.so")) || isFile(File(libDir, "libvlc.so.5"))
                val coreLib = File(libDir, "libvlccore.so.9").takeIf(isFile)
                    ?: File(libDir, "libvlccore.so").takeIf(isFile)
                if (hasSo) VlcInstallation(libDir = libDir, pluginsDir = plugins, coreLib = coreLib) else null
            }
        }
    }

    private fun setPluginsPath(path: String) {
        runCatching {
            if (Platform.isWindows()) {
                NativeLibrary.getInstance("msvcrt").getFunction("_putenv_s")
                    .invokeInt(arrayOf<Any>("VLC_PLUGIN_PATH", path))
            } else {
                NativeLibrary.getInstance("c").getFunction("setenv")
                    .invokeInt(arrayOf<Any>("VLC_PLUGIN_PATH", path, 1))
            }
        }
    }
}
