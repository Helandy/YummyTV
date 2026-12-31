@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package su.afk.yummy.tv.data.account.localauth

import platform.Foundation.NSDefaultRunLoopMode
import platform.Foundation.NSNetService
import platform.Foundation.NSNetServiceDelegateProtocol
import platform.Foundation.NSRunLoop
import platform.UIKit.UIDevice
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/**
 * Публикует локальный сервис сопряжения через Bonjour (`NSNetService`).
 */
internal class IosBonjourAdvertiser {
    fun advertise(
        port: Int,
        onRegistered: (String) -> Unit,
        onFailure: () -> Unit,
    ): () -> Unit {
        val rawName = UIDevice.currentDevice.name
            .filter { it.isLetterOrDigit() || it == ' ' || it == '-' }
            .trim()
        val serviceName = if (rawName.isBlank()) "YummyTv-iOS" else "YummyTv-$rawName".take(63)
        val service = NSNetService(
            domain = IosLocalAuthContract.DOMAIN,
            type = IosLocalAuthContract.SERVICE_TYPE,
            name = serviceName,
            port = port,
        )
        val delegate = object : NSObject(), NSNetServiceDelegateProtocol {
            override fun netServiceDidPublish(sender: NSNetService) {
                onRegistered(sender.name)
            }

            override fun netService(
                sender: NSNetService,
                didNotPublish: Map<Any?, *>,
            ) {
                onFailure()
            }
        }
        dispatch_async(dispatch_get_main_queue()) {
            service.delegate = delegate
            service.scheduleInRunLoop(NSRunLoop.mainRunLoop, forMode = NSDefaultRunLoopMode)
            service.publish()
        }
        return {
            dispatch_async(dispatch_get_main_queue()) {
                service.stop()
                service.delegate = null
            }
        }
    }
}
