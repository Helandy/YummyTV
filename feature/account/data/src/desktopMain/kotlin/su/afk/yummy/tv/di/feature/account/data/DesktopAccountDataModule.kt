package su.afk.yummy.tv.di.feature.account.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.koin.core.module.Module
import org.koin.dsl.module
import su.afk.yummy.tv.data.account.backup.AuthTokenBackup
import su.afk.yummy.tv.data.account.repository.YaniPasskeyRepository
import su.afk.yummy.tv.domain.account.model.DiscoveredDevice
import su.afk.yummy.tv.domain.account.model.LocalAuthServerState
import su.afk.yummy.tv.domain.account.repository.LocalAuthRepository
import su.afk.yummy.tv.domain.account.repository.PasskeyRepository

private object NoOpAuthTokenBackup : AuthTokenBackup {
    override suspend fun save(token: String) = Unit
    override suspend fun restore(): String? = null
    override suspend fun clear() = Unit
}

private object NoOpLocalAuthRepository : LocalAuthRepository {
    override fun startServer(): Flow<LocalAuthServerState> = flowOf(LocalAuthServerState.Idle)
    override suspend fun stopServer() = Unit
    override fun discoverDevices(): Flow<List<DiscoveredDevice>> = flowOf(emptyList())
    override suspend fun transferSession(device: DiscoveredDevice, pin: String, refreshToken: String) = Unit
}

fun desktopAccountDataModule(): Module = module {
    single<AuthTokenBackup> { NoOpAuthTokenBackup }
    single<LocalAuthRepository> { NoOpLocalAuthRepository }
    includes(featureAccountCommonDataModule)
    single<PasskeyRepository> {
        YaniPasskeyRepository(
            api = get(),
            accountRepository = get(),
            extractKey = { error("Passkey attestation is not supported on desktop") },
        )
    }
}
