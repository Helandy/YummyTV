package su.afk.yummy.tv.data.account.localauth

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
import javax.jmdns.ServiceListener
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
import su.afk.yummy.tv.data.account.dto.auth.SessionTransferDto
import su.afk.yummy.tv.data.account.dto.auth.SessionTransferErrorDto
import su.afk.yummy.tv.domain.account.model.DiscoveredDevice
import su.afk.yummy.tv.domain.account.model.LocalAuthError
import su.afk.yummy.tv.domain.account.model.LocalAuthServerState
import su.afk.yummy.tv.domain.account.model.SessionTransferException
import su.afk.yummy.tv.domain.account.repository.LocalAuthRepository

/** Desktop phone-side client: resolves YummyTV DNS-SD services and sends an encrypted session. */
class DesktopLocalAuthRepository(
    private val httpClient: HttpClient,
) : LocalAuthRepository {

    override fun startServer(): Flow<LocalAuthServerState> =
        flowOf(LocalAuthServerState.Error(LocalAuthError.SERVICE_UNAVAILABLE))

    override suspend fun stopServer() = Unit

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

    override suspend fun transferSession(device: DiscoveredDevice, pin: String, refreshToken: String) {
        withContext(Dispatchers.IO) {
            val target = runCatching { InetAddress.getByName(device.host.removePrefix("[").removeSuffix("]")) }
                .getOrNull() as? Inet4Address
            if (device.port !in 1..65535 || target == null ||
                !(target.isSiteLocalAddress || target.isLinkLocalAddress) || target.isLoopbackAddress || target.isMulticastAddress
            ) {
                throw SessionTransferException("Invalid local TV address")
            }
            val encrypted = DesktopLocalAuthCrypto.encrypt(refreshToken, pin)
            val urlHost = target.hostAddress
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

/** Wire-compatible with Android LocalAuthCrypto; never logs or persists the pairing code/token. */
internal object DesktopLocalAuthCrypto {
    private const val CIPHER = "AES/GCM/NoPadding"
    private const val KDF = "PBKDF2WithHmacSHA256"
    private const val TAG_BITS = 128
    private const val KEY_BITS = 256
    private const val SALT_BYTES = 16
    private const val ITERATIONS = 200_000
    private val random = SecureRandom()

    fun encrypt(data: String, pin: String): Payload {
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        val keySpec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_BITS)
        val keyBytes = try {
            SecretKeyFactory.getInstance(KDF).generateSecret(keySpec).encoded
        } finally {
            keySpec.clearPassword()
        }
        val key = SecretKeySpec(keyBytes, "AES")
        keyBytes.fill(0)
        val cipher = Cipher.getInstance(CIPHER)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val encrypted = cipher.doFinal(data.toByteArray(Charsets.UTF_8))
        val encoder = Base64.getEncoder()
        return Payload(
            data = encoder.encodeToString(encrypted),
            iv = encoder.encodeToString(cipher.iv),
            salt = encoder.encodeToString(salt),
        )
    }

    data class Payload(val data: String, val iv: String, val salt: String)
}
