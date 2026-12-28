package su.afk.yummy.tv.di.feature.account.data

import org.koin.dsl.module
import su.afk.yummy.tv.core.network.yani.YaniClientProvider
import su.afk.yummy.tv.data.account.network.YaniAccountApi
import su.afk.yummy.tv.data.account.repository.DefaultAccountMutationErrorNotifier
import su.afk.yummy.tv.data.account.repository.YaniAccountRepository
import su.afk.yummy.tv.data.account.repository.YaniAnimeExtrasRepository
import su.afk.yummy.tv.data.account.repository.YaniDeveloperAppsRepository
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
import su.afk.yummy.tv.domain.account.repository.DeveloperAppsRepository
import su.afk.yummy.tv.domain.account.repository.ProfileNotificationsRepository
import su.afk.yummy.tv.domain.account.repository.ProfileSettingsRepository
import su.afk.yummy.tv.domain.account.repository.UserDirectoryRepository
import su.afk.yummy.tv.domain.account.repository.UserListsRepository
import su.afk.yummy.tv.domain.account.repository.UserProfileContentRepository
import su.afk.yummy.tv.domain.account.repository.UserProfileRepository
import su.afk.yummy.tv.domain.account.repository.UserStatsRepository
import su.afk.yummy.tv.domain.account.repository.VideoSubscriptionRepository
import su.afk.yummy.tv.domain.account.repository.VideoWatchesRepository

val featureAccountCommonDataModule = module {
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
    single<VideoWatchesRepository> { YaniVideoWatchesRepository(get()) }
    single<AnimeExtrasRepository> { YaniAnimeExtrasRepository(get(), get(), get()) }
    single<VideoSubscriptionRepository> { YaniVideoSubscriptionRepository(get(), get(), get()) }
    single<UserStatsRepository> { YaniUserStatsRepository(get(), get(), get()) }
    single<UserProfileRepository> { YaniUserProfileRepository(get(), get(), get()) }
    single<UserProfileContentRepository> { YaniUserProfileContentRepository(get(), get(), get()) }
    single<ProfileNotificationsRepository> { YaniProfileNotificationsRepository(get(), get(), get()) }
    single<ProfileSettingsRepository> { YaniProfileSettingsRepository(get(), get(), get(), get()) }
    single<UserDirectoryRepository> { YaniUserDirectoryRepository(get(), get(), get(), get()) }
    single<DeveloperAppsRepository> { YaniDeveloperAppsRepository(api = get(), settingsStore = get()) }
}
