@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package su.afk.yummy.tv.source.zetflix.data.utils

import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.CPointerVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.get
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.pointed
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.value
import platform.posix.AF_INET
import platform.posix.AF_INET6
import platform.posix.SOCK_STREAM
import platform.posix.addrinfo
import platform.posix.freeaddrinfo
import platform.posix.getaddrinfo
import platform.posix.sockaddr_in
import platform.posix.sockaddr_in6

internal actual fun hasPublicAddress(host: String): Boolean = memScoped {
    val hints = alloc<addrinfo>().apply {
        ai_family = 0 // AF_UNSPEC
        ai_socktype = SOCK_STREAM
    }
    val resPtr = alloc<CPointerVar<addrinfo>>()
    if (getaddrinfo(host, null, hints.ptr, resPtr.ptr) != 0) return false
    val head = resPtr.value ?: return false
    try {
        var foundAny = false
        var current: addrinfo? = head.pointed
        while (current != null) {
            val addr = current.ai_addr
            if (addr != null) {
                when (current.ai_family) {
                    AF_INET -> {
                        foundAny = true
                        val sin = addr.reinterpret<sockaddr_in>().pointed
                        val ip = sin.sin_addr.s_addr
                        val b0 = (ip and 0xFFu).toInt()
                        val b1 = ((ip shr 8) and 0xFFu).toInt()
                        if (!isPublicIpv4(b0, b1)) return false
                    }

                    AF_INET6 -> {
                        foundAny = true
                        val sin6 = addr.reinterpret<sockaddr_in6>().pointed
                        val bytes = sin6.sin6_addr.ptr.reinterpret<ByteVar>()
                        if (!isPublicIpv6(bytes)) return false
                    }
                }
            }
            current = current.ai_next?.pointed
        }
        foundAny
    } finally {
        freeaddrinfo(head)
    }
}

private fun isPublicIpv4(
    b0: Int,
    b1: Int,
): Boolean = when {
    b0 == 0 -> false // 0.0.0.0/8
    b0 == 10 -> false // 10.0.0.0/8
    b0 == 127 -> false // loopback
    b0 == 169 && b1 == 254 -> false // link-local
    b0 == 172 && b1 in 16..31 -> false // 172.16.0.0/12
    b0 == 192 && b1 == 168 -> false // 192.168.0.0/16
    b0 == 100 && (b1 and 192) == 64 -> false // CGNAT 100.64.0.0/10
    b0 in 224..255 -> false // multicast / reserved
    else -> true
}

private fun isPublicIpv6(bytes: kotlinx.cinterop.CPointer<ByteVar>): Boolean {
    val b0 = bytes[0].toInt() and 0xFF
    val b1 = bytes[1].toInt() and 0xFF
    // :: (unspecified) or ::1 (loopback)
    val allPrefixZero = (0..14).all { (bytes[it].toInt() and 0xFF) == 0 }
    if (allPrefixZero && (bytes[15].toInt() and 0xFF) in 0..1) return false
    // fc00::/7 (unique local)
    if ((b0 and 0xFE) == 0xFC) return false
    // fe80::/10 (link-local)
    if (b0 == 0xFE && (b1 and 0xC0) == 0x80) return false
    // ff00::/8 (multicast)
    if (b0 == 0xFF) return false
    return true
}
