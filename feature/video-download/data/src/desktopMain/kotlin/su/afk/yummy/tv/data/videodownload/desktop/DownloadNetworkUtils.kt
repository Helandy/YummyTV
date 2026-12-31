package su.afk.yummy.tv.data.videodownload.desktop

import java.io.File
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.URI
import java.util.concurrent.TimeUnit

/** Ask the OS which adapter routes this host. UDP connect here sends no application data. */
internal fun usesWifi(link: String): Boolean = runCatching {
    val host = InetAddress.getByName(URI(link).host)
    val adapter = DatagramSocket().use { socket ->
        socket.connect(host, 443)
        NetworkInterface.getByInetAddress(socket.localAddress)
    } ?: return false
    val name = adapter.name
    when {
        File("/sys/class/net/$name/wireless").isDirectory -> true
        System.getProperty("os.name").startsWith("Mac") -> name in macWifiAdapters
        else -> listOf("wi-fi", "wireless", "wlan", "802.11").any { adapter.displayName.contains(it, true) }
    }
}.getOrDefault(false)

private val macWifiAdapters by lazy {
    val process = ProcessBuilder("/usr/sbin/networksetup", "-listallhardwareports").start()
    try {
        check(process.waitFor(3, TimeUnit.SECONDS))
        process.inputStream.bufferedReader().use { input ->
            input.readLines().zipWithNext().filter { (line, _) -> line.endsWith("Wi-Fi") }
                .map { (_, line) -> line.substringAfter(": ").trim() }.toSet()
        }
    } finally {
        if (process.isAlive) process.destroyForcibly()
    }
}
