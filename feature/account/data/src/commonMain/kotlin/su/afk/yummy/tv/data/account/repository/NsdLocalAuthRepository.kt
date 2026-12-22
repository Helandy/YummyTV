package su.afk.yummy.tv.data.account.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.domain.account.model.DiscoveredDevice
import su.afk.yummy.tv.domain.account.model.LocalAuthError
import su.afk.yummy.tv.domain.account.model.LocalAuthServerState
import su.afk.yummy.tv.domain.account.repository.LocalAuthRepository

/**
 * Сводит воедино сеанс сопряжения: локальный сервер, анонс в NSD, поиск устройств и передачу сессии.
 * Вся механика живёт в `data.account.localauth`, здесь только порядок шагов и время жизни.
 */
internal class NsdLocalAuthRepository(
    private val start: suspend ((LocalAuthServerState) -> Unit) -> PairingEndpoint,
    private val advertise: (Int, (String) -> Unit, () -> Unit) -> () -> Unit,
    private val discover: () -> Flow<List<DiscoveredDevice>>,
    private val transfer: suspend (DiscoveredDevice, String, String) -> Unit,
) : LocalAuthRepository {

    /** Держим ссылки только ради [stopServer], который приходит извне потока. */
    private val running = MutableStateFlow(emptyList<PairingRun>())

    override fun startServer(): Flow<LocalAuthServerState> = callbackFlow {
        val endpoint = start { trySend(it) }
        val unregister = try {
            advertise(
                endpoint.port,
                { name -> trySend(endpoint.pairing(name)) },
                { trySend(LocalAuthServerState.Error(LocalAuthError.SERVICE_UNAVAILABLE)) },
            )
        } catch (error: Throwable) {
            endpoint.stop()
            throw error
        }
        val run = PairingRun(endpoint.stop, unregister)
        running.update { it + run }

        awaitClose { run.stop() }
    }.flowOn(Dispatchers.IO)

    override suspend fun stopServer() = withContext(Dispatchers.IO) {
        running.value.forEach { it.stop() }
    }

    override fun discoverDevices(): Flow<List<DiscoveredDevice>> = discover()

    override suspend fun transferSession(
        device: DiscoveredDevice,
        pin: String,
        refreshToken: String,
    ) = transfer(device, pin, refreshToken)

    /** Один сеанс: сервер плюс его анонс. Остановка идемпотентна и снимает обе части. */
    private inner class PairingRun(
        private val stopServer: () -> Unit,
        private val unregister: () -> Unit,
    ) {
        fun stop() {
            if (this !in running.getAndUpdate { it - this }) return
            try {
                unregister()
            } finally {
                stopServer()
            }
        }
    }
}

internal class PairingEndpoint(
    val port: Int,
    val stop: () -> Unit,
    val pairing: (String) -> LocalAuthServerState.Pairing,
)
