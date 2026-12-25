package su.afk.yummy.tv.di.feature.account.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.koin.core.module.Module
import org.koin.dsl.module
import su.afk.yummy.tv.data.account.backup.AuthTokenBackup
import su.afk.yummy.tv.data.account.repository.YaniPasskeyRepository
import su.afk.yummy.tv.domain.account.model.DiscoveredDevice
import su.afk.yummy.tv.domain.account.model.LocalAuthServerState
import su.afk.yummy.tv.domain.account.repository.LocalAuthRepository
import su.afk.yummy.tv.domain.account.repository.PasskeyRepository

private object IosNoOpAuthTokenBackup : AuthTokenBackup {
    override suspend fun save(token: String) = Unit
    override suspend fun restore(): String? = null
    override suspend fun clear() = Unit
}

private object IosUnsupportedLocalAuthRepository : LocalAuthRepository {
    override fun startServer(): Flow<LocalAuthServerState> = emptyFlow()
    override suspend fun stopServer() = Unit
    override fun discoverDevices(): Flow<List<DiscoveredDevice>> = emptyFlow()
    override suspend fun transferSession(device: DiscoveredDevice, pin: String, refreshToken: String) {
        error("Local network auth transfer is not supported on iOS yet")
    }
}

fun iosAccountDataModule(): Module = module {
    single<AuthTokenBackup> { IosNoOpAuthTokenBackup }
    single<LocalAuthRepository> { IosUnsupportedLocalAuthRepository }
    includes(featureAccountCommonDataModule)
    single<PasskeyRepository> {
        YaniPasskeyRepository(
            api = get(),
            accountRepository = get(),
            extractKey = { error("Passkey attestation is not supported on iOS yet") },
        )
    }
}
