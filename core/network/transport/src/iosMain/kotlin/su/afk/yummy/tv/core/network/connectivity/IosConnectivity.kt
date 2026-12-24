package su.afk.yummy.tv.core.network.connectivity

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Базовая реализация [NetworkConnectivityMonitor] для iOS MVP.
 * В следующей итерации заменяется на системный `NWPathMonitor`.
 */
class IosConnectivity : NetworkConnectivityMonitor {
    private val _isOnline = MutableStateFlow(true)
    private val _isUnmetered = MutableStateFlow(true)
    private val _isOffline = MutableStateFlow(false)

    override val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()
    override val isUnmetered: StateFlow<Boolean> = _isUnmetered.asStateFlow()
    override val isOffline: StateFlow<Boolean> = _isOffline.asStateFlow()

    override suspend fun isInternetReachable(): Boolean = true
}
