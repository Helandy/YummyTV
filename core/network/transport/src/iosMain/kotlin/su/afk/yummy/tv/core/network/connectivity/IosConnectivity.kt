package su.afk.yummy.tv.core.network.connectivity

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import platform.Network.nw_path_get_status
import platform.Network.nw_path_is_constrained
import platform.Network.nw_path_is_expensive
import platform.Network.nw_path_monitor_cancel
import platform.Network.nw_path_monitor_create
import platform.Network.nw_path_monitor_set_queue
import platform.Network.nw_path_monitor_set_update_handler
import platform.Network.nw_path_monitor_start
import platform.Network.nw_path_status_invalid
import platform.Network.nw_path_status_satisfied
import platform.Network.nw_path_status_unsatisfied
import platform.darwin.dispatch_queue_create

/**
 * Монитор сетевой доступности для iOS поверх системного `NWPathMonitor`.
 * Отслеживает реальное наличие сети (включая выдачу разрешения на сотовые данные/WLAN при первом
 * запуске) и тарифицируемость соединения.
 */
class IosConnectivity : NetworkConnectivityMonitor {
    private val _isOnline = MutableStateFlow(true)
    private val _isUnmetered = MutableStateFlow(true)
    private val _isOffline = MutableStateFlow(false)

    override val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()
    override val isUnmetered: StateFlow<Boolean> = _isUnmetered.asStateFlow()
    override val isOffline: StateFlow<Boolean> = _isOffline.asStateFlow()

    private val monitor = nw_path_monitor_create()
    private val queue = dispatch_queue_create("su.afk.yummy.tv.connectivity", null)

    init {
        nw_path_monitor_set_update_handler(monitor) { path ->
            if (path == null) return@nw_path_monitor_set_update_handler
            val status = nw_path_get_status(path)
            val satisfied = status == nw_path_status_satisfied
            val offline = status == nw_path_status_unsatisfied || status == nw_path_status_invalid
            val unmetered = satisfied && !nw_path_is_expensive(path) && !nw_path_is_constrained(path)
            _isOnline.value = satisfied
            _isOffline.value = offline
            _isUnmetered.value = unmetered
        }
        nw_path_monitor_set_queue(monitor, queue)
        nw_path_monitor_start(monitor)
    }

    override suspend fun isInternetReachable(): Boolean = _isOnline.value

    fun close() {
        nw_path_monitor_cancel(monitor)
    }
}
