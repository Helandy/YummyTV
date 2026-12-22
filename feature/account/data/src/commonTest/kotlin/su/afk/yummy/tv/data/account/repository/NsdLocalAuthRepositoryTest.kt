package su.afk.yummy.tv.data.account.repository

import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import su.afk.yummy.tv.domain.account.model.LocalAuthServerState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class NsdLocalAuthRepositoryTest {
    @Test
    fun closesServerIfAdvertisingFails() = runTest {
        var stops = 0
        val repository = NsdLocalAuthRepository(
            start = {
                PairingEndpoint(8080, { stops++ }) { name ->
                    LocalAuthServerState.Pairing("123", 8080, name, 1)
                }
            },
            advertise = { _, _, _ -> error("no network") },
            discover = { emptyFlow() },
            transfer = { _, _, _ -> },
        )
        assertFailsWith<IllegalStateException> { repository.startServer().first() }
        repository.stopServer()
        assertEquals(1, stops)
    }
}
