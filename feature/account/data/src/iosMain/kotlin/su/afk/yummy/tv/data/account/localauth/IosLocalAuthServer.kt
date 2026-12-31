package su.afk.yummy.tv.data.account.localauth

import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.install
import io.ktor.server.cio.CIO
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.RoutingContext
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import kotlinx.serialization.json.Json
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.data.account.dto.auth.SessionTransferDto
import su.afk.yummy.tv.data.account.dto.auth.SessionTransferErrorDto
import su.afk.yummy.tv.data.account.dto.auth.SessionTransferOkDto
import su.afk.yummy.tv.data.account.utils.IosLocalAuthCrypto
import su.afk.yummy.tv.domain.account.model.LocalAuthError
import su.afk.yummy.tv.domain.account.model.LocalAuthServerState
import su.afk.yummy.tv.domain.account.repository.AccountRepository
import kotlin.concurrent.Volatile
import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.time.Clock

@OptIn(ExperimentalAtomicApi::class)
internal class IosPairingSession(
    val pin: String = IosLocalAuthCrypto.generatePin(),
    ttlMs: Long = DEFAULT_TTL_MS,
    maxAttempts: Int = DEFAULT_MAX_ATTEMPTS,
    private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) {
    private val deadline = now() + ttlMs
    private val attempts = AtomicInt(maxAttempts)

    val attemptsLeft: Int get() = attempts.load()

    @Volatile
    var serviceName: String = ""

    fun rejection(): Rejection? = when {
        now() > deadline -> Rejection.EXPIRED
        attempts.load() <= 0 -> Rejection.EXHAUSTED
        else -> null
    }

    fun registerFailure(): Int {
        while (true) {
            val current = attempts.load()
            val next = (current - 1).coerceAtLeast(0)
            if (attempts.compareAndSet(current, next)) return next
        }
    }

    enum class Rejection { EXPIRED, EXHAUSTED }

    private companion object {
        const val DEFAULT_TTL_MS = 3 * 60 * 1000L
        const val DEFAULT_MAX_ATTEMPTS = 5
    }
}

internal class IosLocalAuthServer(
    private val json: Json,
    private val accountRepository: AccountRepository,
    private val host: String = "0.0.0.0",
) {
    suspend fun start(
        session: IosPairingSession,
        onState: (LocalAuthServerState) -> Unit,
    ): Handle {
        val handle = Handle()
        val engine = embeddedServer(CIO, host = host, port = ANY_FREE_PORT) {
            install(ContentNegotiation) { json(json) }
            routing {
                post(IosLocalAuthContract.TRANSFER_PATH) {
                    handleTransfer(session, handle, onState)
                }
            }
        }.start(wait = false)
        handle.attach(engine)
        return handle
    }

    private suspend fun RoutingContext.handleTransfer(
        session: IosPairingSession,
        handle: Handle,
        onState: (LocalAuthServerState) -> Unit,
    ) {
        if (rejectIfUnavailable(session, onState)) return

        onState(LocalAuthServerState.Transferring)

        val token = runSuspendCatching {
            val dto = call.receive<SessionTransferDto>()
            IosLocalAuthCrypto.decrypt(dto.encryptedToken, dto.iv, dto.salt, session.pin)
        }.getOrElse {
            onState(session.onWrongPin(handle.port))
            call.reject(HttpStatusCode.BadRequest, LocalAuthError.INVALID_PIN)
            return
        }

        runSuspendCatching {
            accountRepository.signInWithToken(token)
        }.getOrElse {
            onState(LocalAuthServerState.Error(LocalAuthError.SIGN_IN_FAILED))
            call.reject(HttpStatusCode.BadGateway, LocalAuthError.SIGN_IN_FAILED)
            return
        }

        call.respond(SessionTransferOkDto())
        onState(LocalAuthServerState.Success)
    }

    private suspend fun RoutingContext.rejectIfUnavailable(
        session: IosPairingSession,
        onState: (LocalAuthServerState) -> Unit,
    ): Boolean = when (session.rejection()) {
        IosPairingSession.Rejection.EXPIRED -> {
            onState(LocalAuthServerState.Error(LocalAuthError.PIN_EXPIRED))
            call.reject(HttpStatusCode.Gone, LocalAuthError.PIN_EXPIRED)
            true
        }

        IosPairingSession.Rejection.EXHAUSTED -> {
            call.reject(HttpStatusCode.TooManyRequests, LocalAuthError.TOO_MANY_ATTEMPTS)
            true
        }

        null -> false
    }

    private fun IosPairingSession.onWrongPin(port: Int): LocalAuthServerState {
        val left = registerFailure()
        return if (left == 0) {
            LocalAuthServerState.Error(LocalAuthError.TOO_MANY_ATTEMPTS)
        } else {
            LocalAuthServerState.Pairing(
                pin = pin,
                port = port,
                serviceName = serviceName,
                attemptsLeft = left,
                lastError = LocalAuthError.INVALID_PIN,
            )
        }
    }

    private suspend fun ApplicationCall.reject(
        status: HttpStatusCode,
        reason: LocalAuthError,
    ) = respond(status, SessionTransferErrorDto(reason.name))

    internal class Handle {
        private lateinit var engine: EmbeddedServer<*, *>

        @Volatile
        private var stopped = false

        var port: Int = 0
            private set

        suspend fun attach(engine: EmbeddedServer<*, *>) {
            this.engine = engine
            port = engine.engine.resolvedConnectors().first().port
        }

        fun stop() {
            if (stopped) return
            stopped = true
            runCatching { engine.stop(STOP_GRACE_MS, STOP_TIMEOUT_MS) }
        }
    }

    private companion object {
        const val ANY_FREE_PORT = 0
        const val STOP_GRACE_MS = 500L
        const val STOP_TIMEOUT_MS = 1_500L
    }
}
