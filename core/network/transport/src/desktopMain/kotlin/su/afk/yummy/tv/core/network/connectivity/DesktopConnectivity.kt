package su.afk.yummy.tv.core.network.connectivity

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.net.NetworkInterface

/** Отслеживает наличие активного не-loopback сетевого адаптера на Desktop для пробуждения сокета. */
class DesktopConnectivity(scope: CoroutineScope) : NetworkConnectivityMonitor {
    override val isOnline: StateFlow<Boolean> = flow {
        while (true) {
            emit(isInternetReachable())
            delay(10_000)
        }
    }.stateIn(scope, SharingStarted.WhileSubscribed(), true)

    override val isOffline: StateFlow<Boolean> =
        isOnline.map { !it }.stateIn(scope, SharingStarted.WhileSubscribed(), false)

    override val isUnmetered: StateFlow<Boolean> = MutableStateFlow(true)

    override suspend fun isInternetReachable(): Boolean = runCatching {
        NetworkInterface.getNetworkInterfaces().asSequence().any { it.isUp && !it.isLoopback }
    }.getOrDefault(false)
}
