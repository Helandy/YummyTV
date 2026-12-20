package su.afk.yummy.tv.desktop.di

import io.ktor.client.HttpClient
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import okio.Path
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.koin.dsl.onClose
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.analytics.api.NoOpAnalyticsTracker
import su.afk.yummy.tv.core.common.coroutines.AppClock
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.BasicErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.error.api.InMemoryRetryStorage
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleProvider
import su.afk.yummy.tv.core.featuretoggle.api.DefaultFeatureToggleProvider
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleUpdateObserver
import su.afk.yummy.tv.core.model.mutation.PendingMutationFlusher
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.network.connectivity.DesktopConnectivity
import su.afk.yummy.tv.core.network.connectivity.NetworkConnectivityMonitor
import su.afk.yummy.tv.core.network.platformClient
import su.afk.yummy.tv.core.network.yani.YaniClientProvider
import su.afk.yummy.tv.core.network.yani.YaniMirrorFallback
import su.afk.yummy.tv.core.network.yani.buildDesktopYaniHttpClient
import su.afk.yummy.tv.core.network.yani.realtime.DefaultYaniRealtimeClient
import su.afk.yummy.tv.core.network.yani.realtime.YaniRealtimeClient
import su.afk.yummy.tv.core.network.yani.realtime.di.RealtimeNetworkModule
import su.afk.yummy.tv.core.network.yummy.StaticMirrorCatalogSearchSource
import su.afk.yummy.tv.core.network.yummy.StaticMirrorYaniMirrorSource
import su.afk.yummy.tv.core.preferences.auth.DesktopSecretStore
import su.afk.yummy.tv.core.preferences.auth.OsKeychainSecretStore
import su.afk.yummy.tv.core.preferences.settings.datastore.defaultDesktopSettingsPath
import su.afk.yummy.tv.core.preferences.settings.datastore.desktopPreferencesModule
import su.afk.yummy.tv.core.storage.di.DesktopStorageModule
import su.afk.yummy.tv.core.storage.di.desktopStorageModule
import su.afk.yummy.tv.core.storage.outbox.PendingMutationSyncScheduler
import su.afk.yummy.tv.data.update.di.desktopUpdateModule
import su.afk.yummy.tv.domain.settings.repository.ClientSettingsRepository
import su.afk.yummy.tv.di.feature.account.data.desktopAccountDataModule
import su.afk.yummy.tv.di.feature.account.domain.featureAccountDomainModule
import su.afk.yummy.tv.di.feature.bloggers.data.featureBloggersDataModule
import su.afk.yummy.tv.di.feature.bloggers.domain.featureBloggersDomainModule
import su.afk.yummy.tv.di.feature.catalog.data.defaultDesktopSearchHistoryPath
import su.afk.yummy.tv.di.feature.catalog.data.desktopCatalogDataModule
import su.afk.yummy.tv.di.feature.catalog.domain.featureCatalogDomainModule
import su.afk.yummy.tv.di.feature.collection.data.featureCollectionDataModule
import su.afk.yummy.tv.di.feature.collection.domain.featureCollectionDomainModule
import su.afk.yummy.tv.di.feature.comments.data.featureCommentsDataModule
import su.afk.yummy.tv.di.feature.comments.domain.featureCommentsDomainModule
import su.afk.yummy.tv.di.feature.details.data.featureDetailsCommonDataModule
import su.afk.yummy.tv.di.feature.details.domain.featureDetailsDomainModule
import su.afk.yummy.tv.di.feature.home.data.desktopHomeDataModule
import su.afk.yummy.tv.di.feature.home.domain.featureHomeDomainModule
import su.afk.yummy.tv.di.feature.library.data.desktopLibraryDataModule
import su.afk.yummy.tv.di.feature.library.domain.featureLibraryDomainModule
import su.afk.yummy.tv.di.feature.main.data.featureMainDataModule
import su.afk.yummy.tv.di.feature.messages.data.featureMessagesDataModule
import su.afk.yummy.tv.di.feature.messages.domain.featureMessagesDomainModule
import su.afk.yummy.tv.di.feature.pages.data.featurePagesDataModule
import su.afk.yummy.tv.di.feature.pages.domain.featurePagesDomainModule
import su.afk.yummy.tv.di.feature.player.desktop.desktopPlaybackModule
import su.afk.yummy.tv.di.feature.posts.data.featurePostsDataModule
import su.afk.yummy.tv.di.feature.posts.domain.featurePostsDomainModule
import su.afk.yummy.tv.di.feature.reviews.data.featureReviewsDataModule
import su.afk.yummy.tv.di.feature.reviews.domain.featureReviewsDomainModule
import su.afk.yummy.tv.di.feature.schedule.data.featureScheduleDataModule
import su.afk.yummy.tv.di.feature.schedule.domain.featureScheduleDomainModule
import su.afk.yummy.tv.di.feature.settings.data.desktopSettingsDataModule
import su.afk.yummy.tv.di.feature.update.domain.releaseHistoryDomainModule
import su.afk.yummy.tv.di.feature.videodownload.data.desktopDownloadDataModule
import su.afk.yummy.tv.di.feature.watching.domain.featureWatchingDomainModule
import su.afk.yummy.tv.di.feature.watchlater.data.featureWatchLaterDataModule
import su.afk.yummy.tv.di.feature.watchlater.domain.featureWatchLaterDomainModule
import su.afk.yummy.tv.feature.account.desktop.di.featureAccountDesktopUiModule
import su.afk.yummy.tv.feature.account.di.featureAccountPresentationModule
import su.afk.yummy.tv.feature.bloggers.desktop.di.featureBloggersDesktopUiModule
import su.afk.yummy.tv.feature.bloggers.di.desktopBloggersPresentationModule
import su.afk.yummy.tv.feature.catalog.desktop.di.featureCatalogDesktopUiModule
import su.afk.yummy.tv.feature.catalog.di.featureCatalogPresentationModule
import su.afk.yummy.tv.feature.collection.desktop.di.featureCollectionDesktopUiModule
import su.afk.yummy.tv.feature.collection.di.desktopCollectionPresentationModule
import su.afk.yummy.tv.feature.comments.desktop.di.featureCommentsDesktopUiModule
import su.afk.yummy.tv.feature.comments.di.commentsPresentationModule
import su.afk.yummy.tv.feature.commonscreen.navigator.CommonScreenDestination
import su.afk.yummy.tv.feature.community.desktop.di.featureCommunityDesktopUiModule
import su.afk.yummy.tv.feature.community.di.featureCommunityPresentationModule
import su.afk.yummy.tv.feature.details.desktop.di.featureDetailsDesktopUiModule
import su.afk.yummy.tv.feature.details.di.desktopDetailsPresentationModule
import su.afk.yummy.tv.feature.details.di.featureDetailsCommonPresentationModule
import su.afk.yummy.tv.feature.faq.desktop.di.featureFaqDesktopUiModule
import su.afk.yummy.tv.feature.faq.di.featureFaqPresentationModule
import su.afk.yummy.tv.feature.glossary.desktop.di.featureGlossaryDesktopUiModule
import su.afk.yummy.tv.feature.glossary.di.featureGlossaryPresentationModule
import su.afk.yummy.tv.feature.home.desktop.di.featureHomeDesktopUiModule
import su.afk.yummy.tv.feature.home.di.desktopHomePresentationModule
import su.afk.yummy.tv.feature.home.di.featureHomeCommonPresentationModule
import su.afk.yummy.tv.feature.library.desktop.di.featureLibraryDesktopUiModule
import su.afk.yummy.tv.feature.library.di.desktopLibraryPresentationModule
import su.afk.yummy.tv.feature.library.di.featureLibraryCommonPresentationModule
import su.afk.yummy.tv.feature.main.desktop.di.featureMainDesktopUiModule
import su.afk.yummy.tv.feature.main.di.desktopWindowModule
import su.afk.yummy.tv.feature.messages.desktop.di.featureMessagesDesktopUiModule
import su.afk.yummy.tv.feature.messages.di.desktopMessagesPresentationModule
import su.afk.yummy.tv.feature.pages.desktop.di.featurePagesDesktopUiModule
import su.afk.yummy.tv.feature.pages.di.featurePagesPresentationModule
import su.afk.yummy.tv.feature.player.desktop.di.featurePlayerDesktopUiModule
import su.afk.yummy.tv.feature.posts.desktop.di.featurePostsDesktopUiModule
import su.afk.yummy.tv.feature.posts.di.desktopPostsPresentationModule
import su.afk.yummy.tv.feature.reviews.desktop.di.featureReviewsDesktopUiModule
import su.afk.yummy.tv.feature.reviews.di.desktopReviewDetailsPresentationModule
import su.afk.yummy.tv.feature.reviews.di.featureReviewsCommonPresentationModule
import su.afk.yummy.tv.feature.schedule.desktop.di.featureScheduleDesktopUiModule
import su.afk.yummy.tv.feature.schedule.di.featureScheduleCommonPresentationModule
import su.afk.yummy.tv.feature.schedule.di.scheduleTimelineModule
import su.afk.yummy.tv.feature.settings.desktop.di.featureSettingsDesktopUiModule
import su.afk.yummy.tv.feature.settings.di.clientSettingsPresentationModule
import su.afk.yummy.tv.feature.settings.di.desktopPreferencesPresentationModule
import su.afk.yummy.tv.feature.update.desktop.di.featureUpdateDesktopUiModule
import su.afk.yummy.tv.feature.videodownload.desktop.di.featureVideoDownloadDesktopUiModule
import su.afk.yummy.tv.feature.videodownload.di.desktopDownloadPresentationModule
import su.afk.yummy.tv.feature.watchlater.desktop.di.featureWatchLaterDesktopUiModule
import su.afk.yummy.tv.feature.watchlater.di.featureWatchLaterPresentationModule

fun desktopMainArchitectureModules(
    httpClient: (() -> HttpClient)? = null,
    downloadDirectory: File? = null,
    settingsPath: Path = defaultDesktopSettingsPath(),
    dbFile: File = DesktopStorageModule.defaultDesktopDatabaseFile(),
    searchHistoryPath: Path = defaultDesktopSearchHistoryPath(),
    secretStore: DesktopSecretStore = OsKeychainSecretStore(),
    env: (String) -> String? = System::getenv,
    sourceModules: List<Module> = applicationModules(),
): List<Module> = sourceModules + listOf(
    su.afk.yummy.tv.di.feature.player.data.featurePlayerDataModule,
    su.afk.yummy.tv.di.feature.player.domain.featurePlayerDomainModule,
    su.afk.yummy.tv.di.feature.player.extractor.featurePlayerExtractorModule,
    su.afk.yummy.tv.core.network.di.desktopSharedHttpClientsModule,
    featureMainDataModule,
    featureWatchingDomainModule,
    featureWatchLaterDataModule,
    featureWatchLaterDomainModule,
    featureWatchLaterPresentationModule,
    desktopWindowModule(),
    desktopSettingsDataModule(env),
    desktopDownloadDataModule(downloadDirectory),
    desktopDownloadPresentationModule(),
    clientSettingsPresentationModule(),
    desktopPreferencesPresentationModule(),
    desktopPlaybackModule(),
    desktopPreferencesModule(filePath = settingsPath, secretStore = secretStore),
    desktopStorageModule(dbFile = dbFile, includeDefaultMutationScheduler = false),
    module {
        single {
            val root = File(System.getProperty("user.home"), ".yummytv")
            su.afk.yummy.tv.core.common.storage.AppDirectories(root, File(root, "cache"))
        }
        single { platformClient() } onClose { it?.close() }
        single<AppClock> {
            object : AppClock {
                override fun nowMillis(): Long = System.currentTimeMillis()
            }
        }
        single<String>(named("appVersionName")) {
            checkNotNull(BasicErrorHandler::class.java.getResourceAsStream("/yummytv-version.txt"))
                .bufferedReader().use { it.readText().trim() }
        }
        single<CoroutineScope>(named("IoApplicationScope")) { CoroutineScope(SupervisorJob() + Dispatchers.IO) } onClose { it?.cancel() }
        single<PendingMutationSyncScheduler> {
            val scope: CoroutineScope = get(named("IoApplicationScope"))
            object : PendingMutationSyncScheduler {
                override fun scheduleFlush() {
                    scope.launch {
                        try {
                            get<PendingMutationFlusher>().flush()
                        } catch (_: Throwable) {
                            // Повторим при следующем триггере/синхронизации.
                        }
                    }
                }
            }
        }
        single<AnalyticsTracker> { NoOpAnalyticsTracker }
        single<FeatureToggleProvider> { DefaultFeatureToggleProvider }
        single<FeatureToggleUpdateObserver> {
            object : FeatureToggleUpdateObserver {
                override val currentActivationId: Long = 0L
                override val updates: Flow<Long> = emptyFlow()
            }
        }
        single<ErrorHandler> {
            val nav = get<INavigationManager>()
            BasicErrorHandler { error ->
                nav.navigate(CommonScreenDestination.ErrorNavigatorDest(error = error))
            }
        }
        single<RetryStorage> { InMemoryRetryStorage() }
        single<HttpClient>(named("YaniDesktopHttpClient")) {
            val clientSettings = get<ClientSettingsRepository>()
            httpClient?.invoke() ?: buildDesktopYaniHttpClient(
                settingsStore = get(),
                yaniAuthPreferences = get(),
                applicationTokens = clientSettings.state.map { it.applicationToken },
                initialApplicationToken = clientSettings.state.value.applicationToken,
                fallbackApplicationToken = { clientSettings.state.value.applicationToken },
                fallbackLanguage = { clientSettings.state.value.language },
                scope = get(named("IoApplicationScope")),
            )
        } onClose { if (httpClient == null) it?.close() }
        single<YaniClientProvider> {
            object : YaniClientProvider {
                override suspend fun get(): HttpClient = get(named("YaniDesktopHttpClient"))
            }
        }
        single {
            YaniMirrorFallback(
                staticMirrorSources = getAll<StaticMirrorYaniMirrorSource>().toSet(),
                staticMirrorCatalogSearchSources = getAll<StaticMirrorCatalogSearchSource>().toSet(),
                settingsStore = get(),
            )
        }
    },
    desktopCatalogDataModule(searchHistoryPath),
    featureCatalogDomainModule,
    desktopHomeDataModule(),
    featureHomeDomainModule,
    desktopLibraryDataModule,
    featureLibraryDomainModule,
    featureDetailsCommonDataModule,
    featureDetailsDomainModule,
    desktopAccountDataModule(),
    featureAccountDomainModule,
    featureScheduleDataModule,
    featureScheduleDomainModule,
    featureCommentsDataModule,
    featureCommentsDomainModule,
    featureCollectionDataModule,
    featureCollectionDomainModule,
    featureReviewsDataModule,
    featureReviewsDomainModule,
    featurePostsDataModule,
    featurePostsDomainModule,
    featureBloggersDataModule,
    featureBloggersDomainModule,
    featureMessagesDataModule,
    featureMessagesDomainModule,
    module {
        single<NetworkConnectivityMonitor> { DesktopConnectivity(get(named("IoApplicationScope"))) }
        single<YaniRealtimeClient> {
            val scope = get<CoroutineScope>(named("IoApplicationScope"))
            DefaultYaniRealtimeClient(
                webSocketFactory = RealtimeNetworkModule.desktopSocketFactory(),
                config = RealtimeNetworkModule.provideYaniRealtimeConfig(),
                authPreferences = get(),
                settingsStore = get(),
                connectivityMonitor = get(),
                scope = scope,
            )
        }
    },
    desktopMessagesPresentationModule(),
    featureCatalogPresentationModule,
    featureHomeCommonPresentationModule,
    desktopHomePresentationModule,
    featureLibraryCommonPresentationModule,
    desktopLibraryPresentationModule,
    featureDetailsCommonPresentationModule,
    desktopDetailsPresentationModule,
    desktopCollectionPresentationModule,
    featureAccountPresentationModule,
    featureFaqPresentationModule,
    featureGlossaryPresentationModule,
    featurePagesDataModule,
    featurePagesDomainModule,
    featurePagesPresentationModule,
    featureScheduleCommonPresentationModule,
    scheduleTimelineModule,
    commentsPresentationModule(replaceDialog = true),
    featureReviewsCommonPresentationModule,
    desktopReviewDetailsPresentationModule,
    desktopPostsPresentationModule,
    featureCommunityPresentationModule,
    desktopUpdateModule,
    releaseHistoryDomainModule,
    desktopBloggersPresentationModule,
    featureMainDesktopUiModule,
    featureAccountDesktopUiModule,
    featureBloggersDesktopUiModule,
    featureCatalogDesktopUiModule,
    featureCollectionDesktopUiModule,
    featureCommentsDesktopUiModule,
    featureCommunityDesktopUiModule,
    featureDetailsDesktopUiModule,
    featureFaqDesktopUiModule,
    featureGlossaryDesktopUiModule,
    featureHomeDesktopUiModule,
    featureLibraryDesktopUiModule,
    featureMessagesDesktopUiModule,
    featurePagesDesktopUiModule,
    featurePlayerDesktopUiModule,
    featurePostsDesktopUiModule,
    featureReviewsDesktopUiModule,
    featureScheduleDesktopUiModule,
    featureSettingsDesktopUiModule,
    featureUpdateDesktopUiModule,
    featureVideoDownloadDesktopUiModule,
    featureWatchLaterDesktopUiModule,
)
