package su.afk.yummy.tv.desktop.di

import su.afk.yummy.tv.data.update.di.desktopUpdateModule
import su.afk.yummy.tv.feature.community.di.featureCommunityPresentationModule
import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import okio.Path
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.koin.dsl.onClose
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.common.coroutines.AppClock
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.featuretoggle.api.FeatureFlag
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleProvider
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleUpdateObserver
import su.afk.yummy.tv.core.model.ErrorItem
import su.afk.yummy.tv.core.model.mutation.PendingMutationFlusher
import su.afk.yummy.tv.core.network.platformClient
import su.afk.yummy.tv.core.network.yani.YaniClientProvider
import su.afk.yummy.tv.core.network.yani.YaniMirrorFallback
import su.afk.yummy.tv.core.network.yani.realtime.YaniRealtimeClient
import su.afk.yummy.tv.core.network.yani.realtime.YaniSocketConnectionState
import su.afk.yummy.tv.core.network.yani.realtime.YaniSocketFrame
import su.afk.yummy.tv.core.preferences.auth.DesktopSecretStore
import su.afk.yummy.tv.core.preferences.auth.OsKeychainSecretStore
import su.afk.yummy.tv.core.preferences.settings.datastore.defaultDesktopSettingsPath
import su.afk.yummy.tv.core.preferences.settings.datastore.desktopPreferencesModule
import su.afk.yummy.tv.core.storage.di.DesktopStorageModule
import su.afk.yummy.tv.core.storage.di.desktopStorageModule
import su.afk.yummy.tv.core.storage.outbox.PendingMutationSyncScheduler
import su.afk.yummy.tv.desktop.network.buildDesktopYaniHttpClient
import su.afk.yummy.tv.di.feature.account.data.desktopAccountDataModule
import su.afk.yummy.tv.di.feature.pages.data.featurePagesDataModule
import su.afk.yummy.tv.di.feature.pages.domain.featurePagesDomainModule
import su.afk.yummy.tv.feature.pages.di.featurePagesPresentationModule
import su.afk.yummy.tv.di.feature.account.domain.featureAccountDomainModule
import su.afk.yummy.tv.di.feature.catalog.data.defaultDesktopSearchHistoryPath
import su.afk.yummy.tv.di.feature.catalog.data.desktopCatalogDataModule
import su.afk.yummy.tv.di.feature.catalog.domain.featureCatalogDomainModule
import su.afk.yummy.tv.di.feature.comments.data.featureCommentsDataModule
import su.afk.yummy.tv.di.feature.comments.domain.featureCommentsDomainModule
import su.afk.yummy.tv.di.feature.collection.data.featureCollectionDataModule
import su.afk.yummy.tv.di.feature.collection.domain.featureCollectionDomainModule
import su.afk.yummy.tv.feature.collection.di.desktopCollectionPresentationModule
import su.afk.yummy.tv.di.feature.details.data.featureDetailsCommonDataModule
import su.afk.yummy.tv.di.feature.details.domain.featureDetailsDomainModule
import su.afk.yummy.tv.di.feature.home.data.desktopHomeDataModule
import su.afk.yummy.tv.di.feature.home.domain.featureHomeDomainModule
import su.afk.yummy.tv.di.feature.library.data.featureLibraryCommonDataModule
import su.afk.yummy.tv.data.library.network.YaniListTransferApi
import su.afk.yummy.tv.domain.library.repository.AnimeListTransferRepository
import su.afk.yummy.tv.data.library.repository.DefaultAnimeListTransferRepository
import su.afk.yummy.tv.data.library.repository.AnimeListFiles
import su.afk.yummy.tv.desktop.library.DesktopAnimeListFiles
import su.afk.yummy.tv.di.feature.library.domain.featureLibraryDomainModule
import su.afk.yummy.tv.di.feature.main.data.featureMainDataModule
import su.afk.yummy.tv.di.feature.player.desktop.desktopPlaybackModule
import su.afk.yummy.tv.di.feature.reviews.data.featureReviewsDataModule
import su.afk.yummy.tv.di.feature.posts.data.featurePostsDataModule
import su.afk.yummy.tv.di.feature.posts.domain.featurePostsDomainModule
import su.afk.yummy.tv.di.feature.bloggers.data.featureBloggersDataModule
import su.afk.yummy.tv.di.feature.bloggers.domain.featureBloggersDomainModule
import su.afk.yummy.tv.di.feature.messages.data.featureMessagesDataModule
import su.afk.yummy.tv.di.feature.messages.domain.featureMessagesDomainModule
import su.afk.yummy.tv.di.feature.reviews.domain.featureReviewsDomainModule
import su.afk.yummy.tv.di.feature.schedule.data.featureScheduleDataModule
import su.afk.yummy.tv.di.feature.schedule.domain.featureScheduleDomainModule
import su.afk.yummy.tv.di.feature.settings.data.desktopSettingsDataModule
import su.afk.yummy.tv.di.feature.videodownload.data.desktopDownloadDataModule
import su.afk.yummy.tv.di.feature.watchlater.data.featureWatchLaterDataModule
import su.afk.yummy.tv.di.feature.watchlater.domain.featureWatchLaterDomainModule
import su.afk.yummy.tv.feature.watchlater.di.featureWatchLaterPresentationModule
import su.afk.yummy.tv.di.feature.watching.domain.featureWatchingDomainModule
import su.afk.yummy.tv.feature.account.di.featureAccountPresentationModule
import su.afk.yummy.tv.feature.catalog.di.featureCatalogPresentationModule
import su.afk.yummy.tv.feature.comments.di.featureCommentsCommonPresentationModule
import su.afk.yummy.tv.feature.details.di.desktopDetailsPresentationModule
import su.afk.yummy.tv.feature.faq.di.featureFaqPresentationModule
import su.afk.yummy.tv.feature.details.di.featureDetailsCommonPresentationModule
import su.afk.yummy.tv.feature.home.di.desktopHomePresentationModule
import su.afk.yummy.tv.feature.home.di.featureHomeCommonPresentationModule
import su.afk.yummy.tv.feature.library.di.desktopLibraryPresentationModule
import su.afk.yummy.tv.feature.library.di.featureLibraryCommonPresentationModule
import su.afk.yummy.tv.feature.main.desktop.navigation.desktopNavigationModule
import su.afk.yummy.tv.feature.main.di.desktopWindowModule
import su.afk.yummy.tv.feature.reviews.di.featureReviewsCommonPresentationModule
import su.afk.yummy.tv.feature.reviews.di.desktopReviewDetailsPresentationModule
import su.afk.yummy.tv.feature.posts.di.desktopPostsPresentationModule
import su.afk.yummy.tv.feature.bloggers.di.desktopBloggersPresentationModule
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.account.IAccountNavigator
import su.afk.yummy.tv.feature.messages.IMessagesNavigator
import su.afk.yummy.tv.feature.messages.chat.ChatViewModel
import su.afk.yummy.tv.feature.messages.chat.handler.ChatMutationHandler
import su.afk.yummy.tv.feature.messages.chat.handler.ChatPollingHandler
import su.afk.yummy.tv.feature.messages.chat.handler.ChatUpdatesHandler
import su.afk.yummy.tv.feature.messages.dialogs.DialogsViewModel
import su.afk.yummy.tv.feature.schedule.di.featureScheduleCommonPresentationModule
import su.afk.yummy.tv.feature.schedule.di.scheduleTimelineModule
import su.afk.yummy.tv.feature.settings.di.clientSettingsPresentationModule
import su.afk.yummy.tv.feature.videodownload.di.desktopDownloadPresentationModule
import java.io.File
import java.util.concurrent.ConcurrentHashMap

private object NoOpAnalyticsTracker : AnalyticsTracker {
    override fun track(eventName: String, params: Map<String, String>) = Unit
    override fun reportError(message: String, throwable: Throwable, groupIdentifier: String?) = Unit
    override fun log(tag: String, throwable: Throwable?, message: () -> String) = Unit
}

private class DesktopErrorHandler(
    private val navigateToError: (ErrorItem) -> Unit,
) : ErrorHandler {
    override fun parse(t: Throwable, navigate: Boolean, retryKey: String?, owner: String?): ErrorItem {
        val item = ErrorItem(
            title = t::class.simpleName.orEmpty(),
            message = t.message.orEmpty(),
            retryKey = retryKey,
        )
        if (navigate) navigateToError(item)
        return item
    }
}

private class DesktopRetryStorage : RetryStorage {
    private val actions = LinkedHashMap<String, () -> Unit>()
    override fun put(key: String, action: () -> Unit) {
        actions[key] = action
    }

    override fun consume(key: String): (() -> Unit)? = actions.remove(key)

    override fun remove(key: String) {
        actions.remove(key)
    }
}

private object DesktopOfflineYaniRealtimeClient : YaniRealtimeClient {
    override val connectionState: StateFlow<YaniSocketConnectionState> =
        MutableStateFlow(YaniSocketConnectionState.DISCONNECTED).asStateFlow()
    override val reconnected: SharedFlow<Unit> = MutableSharedFlow(extraBufferCapacity = 1)
    override fun events(): Flow<YaniSocketFrame> = emptyFlow()
    override fun globalChatEvents(): Flow<YaniSocketFrame> = emptyFlow()
}

private fun desktopMessagesPresentationModule() = module {
    single<YaniRealtimeClient> { DesktopOfflineYaniRealtimeClient }
    single { ConcurrentHashMap<String, String>() }
    factory { ChatMutationHandler(
        sendMessage = get(),
        markMessagesRead = get(),
        editMessage = get(),
        deleteMessage = get(),
        restoreMessage = get(),
        getMessageHistory = get(),
        claimMessage = get(),
        setDialogUserBanned = get(),
    ) }
    factory { ChatPollingHandler(getMessages = get()) }
    factory { ChatUpdatesHandler(
        observeChatRealtime = get(),
        observeRealtimeState = get(),
        pollingHandler = get(),
        getMessages = get(),
    ) }
    factory {
        val nav = get<INavigationManager>()
        val accountNavigator = get<IAccountNavigator>()
        val messagesNavigator = get<IMessagesNavigator>()
        DialogsViewModel(
            errorHandler = get(),
            retryStorage = get(),
            back = nav::back,
            openChat = { nav.navigateDetail(messagesNavigator.chat(it)) },
            login = { nav.navigate(accountNavigator.getAccountDest()) },
            observeAccountSession = get(),
            getDialogs = get(),
            observeDialogsRealtime = get(),
            mutationNotifier = get(),
        )
    }
    factory<ChatViewModel.Factory> {
        val nav = get<INavigationManager>()
        val accountNavigator = get<IAccountNavigator>()
        val drafts = get<ConcurrentHashMap<String, String>>()
        val errorHandler = get<ErrorHandler>()
        val retryStorage = get<RetryStorage>()
        val observeAccountSession = get<su.afk.yummy.tv.domain.account.usecase.ObserveAccountSessionUseCase>()
        val getDialogs = get<su.afk.yummy.tv.domain.messages.usecase.GetDialogsUseCase>()
        val getMessages = get<su.afk.yummy.tv.domain.messages.usecase.GetMessagesUseCase>()
        val updates = get<ChatUpdatesHandler>()
        val mutations = get<ChatMutationHandler>()
        val notifier = get<su.afk.yummy.tv.domain.messages.repository.MessagesMutationRepository>()
        ChatViewModel.Factory { userId, nickname, avatarUrl ->
            ChatViewModel(
                userId = userId,
                nickname = nickname,
                avatarUrl = avatarUrl,
                readDraft = { drafts[it] },
                writeDraft = { key, text -> drafts[key] = text },
                errorHandler = errorHandler,
                retryStorage = retryStorage,
                back = nav::back,
                login = { nav.navigate(accountNavigator.getAccountDest()) },
                openProfile = { nav.navigate(accountNavigator.getUserProfileDest(it)) },
                observeAccountSession = observeAccountSession,
                getDialogs = getDialogs,
                getMessages = getMessages,
                updatesHandler = updates,
                mutationHandler = mutations,
                mutationNotifier = notifier,
            )
        }
    }
}

fun desktopMainArchitectureModules(
    httpClient: (() -> HttpClient)? = null,
    downloadDirectory: File? = null,
    settingsPath: Path = defaultDesktopSettingsPath(),
    dbFile: File = DesktopStorageModule.defaultDesktopDatabaseFile(),
    searchHistoryPath: Path = defaultDesktopSearchHistoryPath(),
    secretStore: DesktopSecretStore = OsKeychainSecretStore(),
    env: (String) -> String? = System::getenv,
): List<Module> = listOf(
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
    desktopPlaybackModule(),
    desktopPreferencesModule(filePath = settingsPath, secretStore = secretStore),
    desktopStorageModule(dbFile = dbFile, includeDefaultMutationScheduler = false),
    module {
        single { platformClient() } onClose { it?.close() }
        single<AppClock> {
            object : AppClock {
                override fun nowMillis(): Long = System.currentTimeMillis()
            }
        }
        single<String>(named("appVersionName")) {
            checkNotNull(DesktopErrorHandler::class.java.getResourceAsStream("/yummytv-version.txt"))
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
        single<FeatureToggleProvider> {
            object : FeatureToggleProvider {
                override fun isEnabled(flag: FeatureFlag.BooleanFlag): Boolean = flag.defaultValue
                override fun getString(flag: FeatureFlag.StringFlag): String = flag.defaultValue
            }
        }
        single<FeatureToggleUpdateObserver> {
            object : FeatureToggleUpdateObserver {
                override val currentActivationId: Long = 0L
                override val updates: Flow<Long> = emptyFlow()
            }
        }
        single<ErrorHandler> {
            val nav = get<su.afk.yummy.tv.core.navigation.manager.INavigationManager>()
            DesktopErrorHandler { error ->
                nav.navigate(
                    su.afk.yummy.tv.feature.main.desktop.navigation.DesktopNavKey.Error(
                        title = error.title,
                        message = error.message,
                        retryKey = error.retryKey,
                    ),
                )
            }
        }
        single<RetryStorage> { DesktopRetryStorage() }
        single<HttpClient>(named("YaniDesktopHttpClient")) {
            httpClient?.invoke() ?: buildDesktopYaniHttpClient(
                settingsStore = get(),
                yaniAuthPreferences = get(),
                clientSettings = get(),
                scope = get(named("IoApplicationScope")),
            )
        } onClose { if (httpClient == null) it?.close() }
        single<YaniClientProvider> {
            object : YaniClientProvider {
                override suspend fun get(): HttpClient = get(named("YaniDesktopHttpClient"))
            }
        }
        single { YaniMirrorFallback(settingsStore = get()) }
    },
    desktopCatalogDataModule(searchHistoryPath),
    featureCatalogDomainModule,
    desktopHomeDataModule(),
    featureHomeDomainModule,
    featureLibraryCommonDataModule,
    module {
        factory { YaniListTransferApi(clientProvider = get<YaniClientProvider>()::get) }
        single<AnimeListFiles> { DesktopAnimeListFiles() }
        factory {
            DefaultAnimeListTransferRepository(
                files = get(),
                api = get(),
                settingsStore = get(),
                libraryStorage = get(),
                watchProgressStorage = get(),
                clock = get(),
            )
        }
        single<AnimeListTransferRepository> { get<DefaultAnimeListTransferRepository>() }
    },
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
    featurePagesDataModule,
    featurePagesDomainModule,
    featurePagesPresentationModule,
    featureScheduleCommonPresentationModule,
    scheduleTimelineModule,
    featureCommentsCommonPresentationModule,
    featureReviewsCommonPresentationModule,
    desktopReviewDetailsPresentationModule,
    desktopPostsPresentationModule,
    featureCommunityPresentationModule,
    desktopUpdateModule,
    desktopBloggersPresentationModule,
    desktopNavigationModule(),
)
