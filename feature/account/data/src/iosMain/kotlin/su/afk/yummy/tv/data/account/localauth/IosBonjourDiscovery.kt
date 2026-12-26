@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package su.afk.yummy.tv.data.account.localauth

import kotlinx.cinterop.ObjCSignatureOverride
import kotlinx.cinterop.pointed
import kotlinx.cinterop.reinterpret
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import platform.Foundation.NSData
import platform.Foundation.NSDefaultRunLoopMode
import platform.Foundation.NSNetService
import platform.Foundation.NSNetServiceBrowser
import platform.Foundation.NSNetServiceBrowserDelegateProtocol
import platform.Foundation.NSNetServiceDelegateProtocol
import platform.Foundation.NSRunLoop
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import platform.posix.AF_INET
import platform.posix.sockaddr
import platform.posix.sockaddr_in
import su.afk.yummy.tv.domain.account.model.DiscoveredDevice

internal object IosLocalAuthContract {
    const val SERVICE_TYPE = "_yummytv_auth._tcp."
    const val DOMAIN = "local."
    const val TRANSFER_PATH = "/transfer"
}

/**
 * Поиск устройств YummyTV в локальной сети через Apple Bonjour (`NSNetServiceBrowser`).
 */
internal class IosBonjourDiscovery {
    fun discover(): Flow<List<DiscoveredDevice>> = callbackFlow {
        val discoveredServices = mutableMapOf<String, NSNetService>()
        val resolvedDevices = mutableMapOf<String, DiscoveredDevice>()
        val serviceDelegates = mutableMapOf<String, NSNetServiceDelegateProtocol>()

        fun emitDevices() {
            trySend(resolvedDevices.values.sortedBy { it.name })
        }

        val browser = NSNetServiceBrowser()
        val browserDelegate = object : NSObject(), NSNetServiceBrowserDelegateProtocol {
            @ObjCSignatureOverride
            override fun netServiceBrowser(
                browser: NSNetServiceBrowser,
                didFindService: NSNetService,
                moreComing: Boolean,
            ) {
                val key = didFindService.name
                discoveredServices[key] = didFindService
                val resolveDelegate = object : NSObject(), NSNetServiceDelegateProtocol {
                    override fun netServiceDidResolveAddress(sender: NSNetService) {
                        val port = sender.port.toInt()
                        if (port <= 0) return
                        val host = extractIpv4Address(sender.addresses)
                            ?: sender.hostName?.trimEnd('.')
                            ?: return
                        resolvedDevices[sender.name] = DiscoveredDevice(
                            id = sender.name,
                            name = sender.name,
                            host = host,
                            port = port,
                        )
                        emitDevices()
                    }
                }
                serviceDelegates[key] = resolveDelegate
                didFindService.delegate = resolveDelegate
                didFindService.resolveWithTimeout(5.0)
            }

            @ObjCSignatureOverride
            override fun netServiceBrowser(
                browser: NSNetServiceBrowser,
                didRemoveService: NSNetService,
                moreComing: Boolean,
            ) {
                val key = didRemoveService.name
                discoveredServices.remove(key)?.stop()
                serviceDelegates.remove(key)
                if (resolvedDevices.remove(key) != null) {
                    emitDevices()
                }
            }
        }

        dispatch_async(dispatch_get_main_queue()) {
            browser.delegate = browserDelegate
            browser.scheduleInRunLoop(NSRunLoop.mainRunLoop, forMode = NSDefaultRunLoopMode)
            browser.searchForServicesOfType(IosLocalAuthContract.SERVICE_TYPE, inDomain = IosLocalAuthContract.DOMAIN)
        }

        awaitClose {
            dispatch_async(dispatch_get_main_queue()) {
                browser.stop()
                browser.delegate = null
                discoveredServices.values.forEach { it.stop() }
                discoveredServices.clear()
                serviceDelegates.clear()
                resolvedDevices.clear()
            }
        }
    }

    private fun extractIpv4Address(addresses: List<*>?): String? {
        if (addresses == null) return null
        for (item in addresses) {
            val data = item as? NSData ?: continue
            val bytes = data.bytes ?: continue
            val sa = bytes.reinterpret<sockaddr>().pointed
            if (sa.sa_family.toInt() != AF_INET) continue
            val addr = bytes.reinterpret<sockaddr_in>().pointed.sin_addr.s_addr
            val b0 = addr and 0xFFu
            val b1 = (addr shr 8) and 0xFFu
            val b2 = (addr shr 16) and 0xFFu
            val b3 = (addr shr 24) and 0xFFu
            val ip = "$b0.$b1.$b2.$b3"
            if (ip != "0.0.0.0") return ip
        }
        return null
    }
}
