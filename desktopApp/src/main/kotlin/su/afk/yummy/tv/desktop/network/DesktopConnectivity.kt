package su.afk.yummy.tv.desktop.network

import java.net.NetworkInterface
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import su.afk.yummy.tv.core.network.connectivity.NetworkConnectivityMonitor

/** A change of active adapter wakes the socket reconnect loop. */
internal class DesktopConnectivity(scope: CoroutineScope) : NetworkConnectivityMonitor {
    override val isOnline = flow {
        while (true) {
            emit(isInternetReachable())
            delay(10_000)
        }
    }.stateIn(scope, SharingStarted.WhileSubscribed(), true)
    override val isOffline = isOnline.map { !it }.stateIn(scope, SharingStarted.WhileSubscribed(), false)
    override val isUnmetered = MutableStateFlow(false)
    override suspend fun isInternetReachable() = runCatching {
        NetworkInterface.getNetworkInterfaces().asSequence().any { it.isUp && !it.isLoopback }
    }.getOrDefault(false)
}
