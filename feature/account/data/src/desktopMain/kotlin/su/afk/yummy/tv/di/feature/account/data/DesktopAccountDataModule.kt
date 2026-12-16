package su.afk.yummy.tv.di.feature.account.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.koin.core.module.Module
import org.koin.dsl.module
import su.afk.yummy.tv.core.network.yani.YaniClientProvider
import su.afk.yummy.tv.data.account.backup.AuthTokenBackup
import su.afk.yummy.tv.domain.account.model.DiscoveredDevice
import su.afk.yummy.tv.domain.account.model.LocalAuthServerState
import su.afk.yummy.tv.domain.account.repository.LocalAuthRepository
import su.afk.yummy.tv.data.account.network.YaniAccountApi
import su.afk.yummy.tv.data.account.repository.DefaultAccountMutationErrorNotifier
import su.afk.yummy.tv.data.account.repository.YaniAccountRepository
import su.afk.yummy.tv.data.account.repository.YaniAnimeExtrasRepository
import su.afk.yummy.tv.data.account.repository.YaniPasskeyRepository
import su.afk.yummy.tv.data.account.repository.YaniProfileNotificationsRepository
import su.afk.yummy.tv.data.account.repository.YaniProfileSettingsRepository
import su.afk.yummy.tv.data.account.repository.YaniUserDirectoryRepository
import su.afk.yummy.tv.data.account.repository.YaniUserListsRepository
import su.afk.yummy.tv.data.account.repository.YaniUserProfileContentRepository
import su.afk.yummy.tv.data.account.repository.YaniUserProfileRepository
import su.afk.yummy.tv.data.account.repository.YaniUserStatsRepository
import su.afk.yummy.tv.data.account.repository.YaniVideoSubscriptionRepository
import su.afk.yummy.tv.data.account.repository.YaniVideoWatchesRepository
import su.afk.yummy.tv.data.account.repository.delegate.AccountProfileCacheDelegate
import su.afk.yummy.tv.data.account.repository.delegate.AccountSessionsDelegate
import su.afk.yummy.tv.domain.account.repository.AccountMutationErrorRepository
import su.afk.yummy.tv.domain.account.repository.AccountRepository
import su.afk.yummy.tv.domain.account.repository.AnimeExtrasRepository
import su.afk.yummy.tv.domain.account.repository.PasskeyRepository
import su.afk.yummy.tv.domain.account.repository.ProfileNotificationsRepository
import su.afk.yummy.tv.domain.account.repository.ProfileSettingsRepository
import su.afk.yummy.tv.domain.account.repository.UserDirectoryRepository
import su.afk.yummy.tv.domain.account.repository.UserListsRepository
import su.afk.yummy.tv.domain.account.repository.UserProfileContentRepository
import su.afk.yummy.tv.domain.account.repository.UserProfileRepository
import su.afk.yummy.tv.domain.account.repository.UserStatsRepository
import su.afk.yummy.tv.domain.account.repository.VideoSubscriptionRepository
import su.afk.yummy.tv.domain.account.repository.VideoWatchesRepository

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
    single {
        val clientProvider = get<YaniClientProvider>()
        YaniAccountApi(clientProvider::get, get(), get())
    }
    single<AccountMutationErrorRepository> { DefaultAccountMutationErrorNotifier() }
    single {
        AccountProfileCacheDelegate(
            api = get(),
            settingsStore = get(),
            accountStorage = get(),
            analyticsTracker = get(),
        )
    }
    single {
        AccountSessionsDelegate(
            api = get(),
            settingsStore = get(),
            yaniAuthPreferences = get(),
            accountStorage = get(),
            documentCache = get(),
            animeStorage = get(),
            authTokenBackup = get(),
            pendingMutationFlusher = get(),
            profileCache = get(),
        )
    }
    single<AccountRepository> {
        YaniAccountRepository(
            api = get(),
            settingsStore = get(),
            yaniAuthPreferences = get(),
            accountStorage = get(),
            analyticsTracker = get(),
            authTokenBackup = get(),
            profileCache = get(),
            sessionsDelegate = get(),
        )
    }
    single<UserListsRepository> { YaniUserListsRepository(get(), get(), get()) }
    single<PasskeyRepository> {
        YaniPasskeyRepository(
            api = get(),
            accountRepository = get(),
            extractKey = { error("Passkey attestation is not supported on desktop") },
        )
    }
    single<VideoWatchesRepository> { YaniVideoWatchesRepository(get()) }
    single<AnimeExtrasRepository> { YaniAnimeExtrasRepository(get(), get(), get()) }
    single<VideoSubscriptionRepository> { YaniVideoSubscriptionRepository(get(), get(), get()) }
    single<UserStatsRepository> { YaniUserStatsRepository(get(), get(), get()) }
    single<UserProfileRepository> { YaniUserProfileRepository(get(), get(), get()) }
    single<UserProfileContentRepository> { YaniUserProfileContentRepository(get(), get(), get()) }
    single<ProfileNotificationsRepository> { YaniProfileNotificationsRepository(get(), get(), get()) }
    single<ProfileSettingsRepository> { YaniProfileSettingsRepository(get(), get(), get(), get()) }
    single<UserDirectoryRepository> { YaniUserDirectoryRepository(get(), get(), get()) }
}
