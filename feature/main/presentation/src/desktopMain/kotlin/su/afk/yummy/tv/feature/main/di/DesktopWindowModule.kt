package su.afk.yummy.tv.feature.main.di

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.core.featuretoggle.api.VersionSupportChecker
import su.afk.yummy.tv.core.model.seasonal.seasonalAnnouncementKey
import su.afk.yummy.tv.core.model.seasonal.seasonalThemeAt
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.network.connectivity.NetworkConnectivityMonitor
import su.afk.yummy.tv.core.preferences.settings.WatchedEpisodeRuleSync
import su.afk.yummy.tv.domain.update.model.AppRelease
import su.afk.yummy.tv.domain.update.repository.UpdatePrefetchRepository
import su.afk.yummy.tv.domain.update.usecase.CheckAppUpdateUseCase
import su.afk.yummy.tv.domain.update.usecase.GetLatestAppReleaseUseCase
import su.afk.yummy.tv.feature.main.MainAnalytics
import su.afk.yummy.tv.feature.main.MainViewModel
import su.afk.yummy.tv.feature.main.desktop.handler.DesktopEpisodeNoticeHandler
import su.afk.yummy.tv.feature.main.handler.MainSideEffectsHandler
import su.afk.yummy.tv.feature.main.resources.Res
import su.afk.yummy.tv.feature.main.resources.main_mutation_error_toast
import su.afk.yummy.tv.feature.update.navigator.UpdateDestination

fun desktopWindowModule() = module {
    single {
        WatchedEpisodeRuleSync(settingsStore = get(), scope = get(named("IoApplicationScope"))).apply { start() }
    }
    factory { MainAnalytics(tracker = get()) }
    factory {
        val noOpPrefetch = object : UpdatePrefetchRepository {
            override suspend fun cachedRelease(): AppRelease? = null
            override suspend fun prepare(release: AppRelease, automatic: Boolean): Boolean = false
            override suspend fun clear() = Unit
        }
        val versionSupportChecker = object : VersionSupportChecker {
            override fun isCurrentVersionSupported(): Boolean = true
        }
        MainSideEffectsHandler(
            checkAppUpdate = CheckAppUpdateUseCase(
                latest = GetLatestAppReleaseUseCase(get()),
                prefetch = noOpPrefetch,
                current = get(named("appVersionName")),
            ),
            versionSupportChecker = versionSupportChecker,
            getAccountSession = get(),
            refreshAccount = get(),
            restoreAccountSession = get(),
            settingsStore = get(),
            syncRemoteLibrary = get(),
            getNotificationCounts = get(),
        )
    }
    factory {
        val nav = get<INavigationManager>()
        val stringProvider = get<StringProvider>()
        val networkConnectivityMonitor = get<NetworkConnectivityMonitor>()
        get<WatchedEpisodeRuleSync>()
        MainViewModel(
            errorHandler = get(),
            retryStorage = get(),
            analytics = get(),
            settingsStore = get(),
            switchRoot = { tab, pop -> nav.switchRoot(root = tab, reselectPopToRoot = pop) },
            openSetup = {},
            showUpdate = { result ->
                val destination = UpdateDestination(
                    version = result.version,
                    apkUrl = result.apkUrl,
                    changelog = result.changelog,
                    required = result.required,
                    updatesCount = result.updatesCount,
                    isPrerelease = result.isPrerelease,
                )
                // Обязательное обновление заменяет текущий экран: уйти назад с него нельзя.
                if (result.required) {
                    nav.replace(destination)
                } else {
                    nav.navigate(destination)
                }
            },
            featureToggleUpdateObserver = get(),
            observeAccountSession = get(),
            mainSideEffectsHandler = get(),
            accountMutationErrorRepository = get(),
            mutationMessage = { stringProvider.getString(Res.string.main_mutation_error_toast) },
            themeAt = ::seasonalThemeAt,
            announcementKey = ::seasonalAnnouncementKey,
            online = networkConnectivityMonitor.isOnline,
            yaniMirrorFallback = get(),
            consumePendingSetup = { false },
            observeLibraryListStatuses = get(),
            observeLibraryUserRatings = get(),
            appClock = get(),
        )
    }
    factory { DesktopEpisodeNoticeHandler(get(), get(), get(), get(), get(), get(), get(), get()) }
}
