package su.afk.yummy.tv.di.feature.account.data

import io.ktor.client.HttpClient
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.network.yani.YaniApiJson
import su.afk.yummy.tv.data.account.backup.AuthTokenBackup
import su.afk.yummy.tv.data.account.backup.IosAuthTokenBackup
import su.afk.yummy.tv.data.account.localauth.IosBonjourAdvertiser
import su.afk.yummy.tv.data.account.localauth.IosBonjourDiscovery
import su.afk.yummy.tv.data.account.localauth.IosLocalAuthServer
import su.afk.yummy.tv.data.account.localauth.IosPairingSession
import su.afk.yummy.tv.data.account.localauth.IosSessionTransferClient
import su.afk.yummy.tv.data.account.repository.NsdLocalAuthRepository
import su.afk.yummy.tv.data.account.repository.PairingEndpoint
import su.afk.yummy.tv.data.account.repository.YaniPasskeyRepository
import su.afk.yummy.tv.domain.account.model.LocalAuthServerState
import su.afk.yummy.tv.domain.account.repository.LocalAuthRepository
import su.afk.yummy.tv.domain.account.repository.PasskeyRepository

fun iosAccountDataModule(): Module = module {
    single<AuthTokenBackup> { IosAuthTokenBackup() }
    single<LocalAuthRepository> {
        val server = IosLocalAuthServer(
            json = YaniApiJson,
            accountRepository = get(),
        )
        val advertiser = IosBonjourAdvertiser()
        val discovery = IosBonjourDiscovery()
        val transferClient = IosSessionTransferClient(
            httpClient = get<HttpClient>(named("UnauthenticatedJsonClient")),
        )
        NsdLocalAuthRepository(
            start = { onState ->
                val session = IosPairingSession()
                val handle = server.start(session, onState)
                PairingEndpoint(
                    port = handle.port,
                    stop = handle::stop,
                    pairing = { name ->
                        session.serviceName = name
                        LocalAuthServerState.Pairing(
                            pin = session.pin,
                            port = handle.port,
                            serviceName = name,
                            attemptsLeft = session.attemptsLeft,
                        )
                    },
                )
            },
            advertise = advertiser::advertise,
            discover = discovery::discover,
            transfer = transferClient::transfer,
        )
    }
    includes(featureAccountCommonDataModule)
    single<PasskeyRepository> {
        YaniPasskeyRepository(
            api = get(),
            accountRepository = get(),
            extractKey = { error("Passkey attestation is not supported on iOS yet") },
        )
    }
}
