package su.afk.yummy.tv.source.zetflix.data.utils

import java.net.InetAddress

internal actual fun hasPublicAddress(host: String): Boolean = runCatching {
    val addresses = InetAddress.getAllByName(host)
    addresses.isNotEmpty() && addresses.all {
        !it.isAnyLocalAddress && !it.isLoopbackAddress && !it.isSiteLocalAddress &&
            !it.isLinkLocalAddress && !it.isMulticastAddress &&
            !(it.address.size == 16 && (it.address[0].toInt() and 254) == 252) &&
            !(it.address.size == 4 && it.address[0].toInt() == 100 && (it.address[1].toInt() and 192) == 64)
    }
}.getOrDefault(false)
