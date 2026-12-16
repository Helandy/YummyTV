package su.afk.yummy.tv.data.account.repository

import su.afk.yummy.tv.data.account.localauth.LocalAuthServer
import su.afk.yummy.tv.data.account.localauth.NsdAdvertiser
import su.afk.yummy.tv.data.account.localauth.NsdDeviceDiscovery
import su.afk.yummy.tv.data.account.localauth.PairingSession
import su.afk.yummy.tv.data.account.localauth.SessionTransferClient
import su.afk.yummy.tv.domain.account.model.LocalAuthServerState

internal fun createAndroidLocalAuthRepository(
    server: LocalAuthServer,
    advertiser: NsdAdvertiser,
    discovery: NsdDeviceDiscovery,
    transferClient: SessionTransferClient,
): NsdLocalAuthRepository = NsdLocalAuthRepository(
    start = { emit ->
        val session = PairingSession()
        val handle = server.start(session, emit)
        PairingEndpoint(handle.port, handle::stop) { name ->
            session.serviceName = name
            LocalAuthServerState.Pairing(session.pin, handle.port, name, session.attemptsLeft)
        }
    },
    advertise = { port, ready, failed -> advertiser.register(port, ready, failed)::unregister },
    discover = discovery::devices,
    transfer = transferClient::transfer,
)
