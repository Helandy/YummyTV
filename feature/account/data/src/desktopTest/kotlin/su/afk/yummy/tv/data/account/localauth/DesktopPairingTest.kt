package su.afk.yummy.tv.data.account.localauth

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import su.afk.yummy.tv.data.account.dto.auth.SessionTransferDto
import su.afk.yummy.tv.data.account.utils.LocalAuthCrypto
import su.afk.yummy.tv.domain.account.model.LocalAuthServerState
import su.afk.yummy.tv.domain.account.model.YaniAccount
import su.afk.yummy.tv.domain.account.repository.AccountRepository
import java.lang.reflect.Proxy
import java.net.HttpURLConnection
import java.net.URI
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals

class DesktopPairingTest {
    @Test fun receivesSessionOnLoopback() = runBlocking {
        val token = CompletableFuture<String>()
        val success = CompletableFuture<Boolean>()
        val type = AccountRepository::class.java
        val repository = Proxy.newProxyInstance(type.classLoader, arrayOf(type)) { _, method, args ->
            check(method.name == "signInWithToken")
            token.complete(args.first() as String)
            YaniAccount(1, "test")
        } as AccountRepository
        val session = PairingSession()
        val handle = LocalAuthServer(Json, repository, "127.0.0.1").start(session) {
            if (it == LocalAuthServerState.Success) success.complete(true)
        }
        try {
            val payload = LocalAuthCrypto.encrypt("test-session", session.pin)
            val body = Json.encodeToString(SessionTransferDto(payload.data, payload.iv, payload.salt))
            val connection = URI(
                "http://127.0.0.1:${handle.port}/transfer",
            ).toURL().openConnection() as HttpURLConnection
            try {
                connection.doOutput = true
                connection.readTimeout = 5_000
                connection.connectTimeout = 5_000
                connection.setRequestProperty("Content-Type", "application/json")
                connection.outputStream.use { it.write(body.toByteArray()) }
                assertEquals(200, connection.responseCode)
                assertEquals("test-session", token.get(3, TimeUnit.SECONDS))
                assertEquals(true, success.get(3, TimeUnit.SECONDS))
            } finally {
                connection.disconnect()
            }
        } finally {
            handle.stop()
        }
    }
}
