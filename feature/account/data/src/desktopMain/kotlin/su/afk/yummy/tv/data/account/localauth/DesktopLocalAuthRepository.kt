package su.afk.yummy.tv.data.account.localauth

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import su.afk.yummy.tv.data.account.dto.auth.SessionTransferDto
import su.afk.yummy.tv.data.account.dto.auth.SessionTransferErrorDto
import su.afk.yummy.tv.data.account.repository.NsdLocalAuthRepository
import su.afk.yummy.tv.data.account.repository.PairingEndpoint
import su.afk.yummy.tv.data.account.utils.LocalAuthCrypto
import su.afk.yummy.tv.domain.account.model.DiscoveredDevice
import su.afk.yummy.tv.domain.account.model.LocalAuthError
import su.afk.yummy.tv.domain.account.model.LocalAuthServerState
import su.afk.yummy.tv.domain.account.model.SessionTransferException
import su.afk.yummy.tv.domain.account.repository.AccountRepository
import su.afk.yummy.tv.domain.account.repository.LocalAuthRepository
import java.io.IOException
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.security.SecureRandom
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import javax.jmdns.JmDNS
import javax.jmdns.ServiceEvent
import javax.jmdns.ServiceInfo
import javax.jmdns.ServiceListener

/** Advertise a receiving session or discover a nearby device for an explicit transfer. */
class DesktopLocalAuthRepository(
    private val httpClient: HttpClient,
    accountRepository: AccountRepository,
) : LocalAuthRepository {

    private val server = LocalAuthServer(Json { ignoreUnknownKeys = true }, accountRepository)
    private val pairing = NsdLocalAuthRepository(
        start = { emit ->
            val session = PairingSession()
            val handle = server.start(session, emit)
            PairingEndpoint(handle.port, handle::stop) { name ->
                session.serviceName = name
                LocalAuthServerState.Pairing(session.pin, handle.port, name, session.attemptsLeft)
            }
        },
        advertise = { port, ready, failed ->
            val services = localIpv4Addresses().mapNotNull { address ->
                runCatching {
                    val dns = JmDNS.create(address)
                    try {
                        val info = ServiceInfo.create(SERVICE_TYPE, "YummyTV-Desktop", port, "YummyTV")
                        dns.registerService(info)
                        dns to info
                    } catch (error: Exception) {
                        dns.close()
                        throw error
                    }
                }.getOrNull()
            }
            if (services.isEmpty()) failed() else ready(services.first().second.name)
            val close: () -> Unit = { services.forEach { (dns, _) -> runCatching { dns.close() } } }
            close
        },
        discover = ::discoverDevices,
        transfer = ::transferSession,
    )

    override fun startServer(): Flow<LocalAuthServerState> = pairing.startServer()

    override suspend fun stopServer() = pairing.stopServer()

    override fun discoverDevices(): Flow<List<DiscoveredDevice>> = callbackFlow {
        val addresses = localIpv4Addresses()
        val browsers = CopyOnWriteArrayList<JmDNS>()
        val devices = ConcurrentHashMap<String, DiscoveredDevice>()
        trySend(emptyList())

        val listener = object : ServiceListener {
            override fun serviceAdded(event: ServiceEvent) {
                browsers.forEach { browser ->
                    runCatching { browser.requestServiceInfo(event.type, event.name, true) }
                }
            }

            override fun serviceRemoved(event: ServiceEvent) {
                if (devices.remove(event.name) != null) trySend(devices.values.sortedBy { it.name })
            }

            override fun serviceResolved(event: ServiceEvent) {
                val info = event.info ?: return
                val host = info.inetAddresses
                    .filterIsInstance<Inet4Address>()
                    .firstOrNull {
                        (it.isSiteLocalAddress || it.isLinkLocalAddress) &&
                            !it.isAnyLocalAddress && !it.isLoopbackAddress && !it.isMulticastAddress
                    }
                    ?.hostAddress ?: return
                if (info.port !in 1..65535) return
                devices[event.name] = DiscoveredDevice(
                    id = event.name,
                    name = info.name.ifBlank { event.name },
                    host = host,
                    port = info.port,
                )
                trySend(devices.values.sortedBy { it.name.lowercase() })
            }
        }

        try {
            addresses.forEach { address ->
                runCatching { JmDNS.create(address, "YummyTV-Desktop") }
                    .onSuccess { browser ->
                        browsers += browser
                        browser.addServiceListener(SERVICE_TYPE, listener)
                    }
            }
            if (browsers.isEmpty()) throw IOException("No active IPv4 network interface for local discovery")
        } catch (error: Throwable) {
            browsers.forEach { runCatching { it.close() } }
            throw error
        }

        awaitClose {
            browsers.forEach { browser ->
                runCatching { browser.removeServiceListener(SERVICE_TYPE, listener) }
                runCatching { browser.close() }
            }
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun transferSession(
        device: DiscoveredDevice,
        pin: String,
        refreshToken: String,
    ) {
        withContext(Dispatchers.IO) {
            val target = runCatching { InetAddress.getByName(device.host.removePrefix("[").removeSuffix("]")) }
                .getOrNull() as? Inet4Address
            val isPrivateLan = target?.let { it.isSiteLocalAddress || it.isLinkLocalAddress } == true
            val isForbiddenLan = target?.let { it.isLoopbackAddress || it.isMulticastAddress } == true
            if (device.port !in 1..65535 || !isPrivateLan || isForbiddenLan) {
                throw SessionTransferException("Invalid local TV address")
            }
            val encrypted = LocalAuthCrypto.encrypt(refreshToken, pin)
            val urlHost = checkNotNull(target).hostAddress
            val response = httpClient.post("http://$urlHost:${device.port}/transfer") {
                contentType(ContentType.Application.Json)
                setBody(SessionTransferDto(encryptedToken = encrypted.data, iv = encrypted.iv, salt = encrypted.salt))
            }
            if (!response.status.isSuccess()) {
                throw SessionTransferException(
                    message = "Session transfer failed: ${response.status.value}",
                    reason = response.localAuthFailureReason(),
                )
            }
        }
    }

    private suspend fun HttpResponse.localAuthFailureReason(): LocalAuthError? =
        runCatching { LocalAuthError.valueOf(body<SessionTransferErrorDto>().error) }.getOrNull()

    private fun localIpv4Addresses(): List<InetAddress> = runCatching {
        NetworkInterface.getNetworkInterfaces().toList()
            .filter { it.isUp && !it.isLoopback && it.supportsMulticast() }
            .flatMap { it.inetAddresses.toList() }
            .filterIsInstance<Inet4Address>()
            .filter {
                (it.isSiteLocalAddress || it.isLinkLocalAddress) &&
                    !it.isAnyLocalAddress && !it.isLoopbackAddress && !it.isMulticastAddress
            }
            .distinctBy { it.hostAddress }
    }.getOrDefault(emptyList())

    private companion object {
        const val SERVICE_TYPE = "_yummytv_auth._tcp.local."
    }
}
