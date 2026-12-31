package su.afk.yummy.tv.desktop.di

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okio.Path.Companion.toPath
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinApplication
import su.afk.yummy.tv.core.common.storage.AppDirectories
import su.afk.yummy.tv.core.model.mutation.PendingMutationFlusher
import su.afk.yummy.tv.core.model.settings.BackgroundStyle
import su.afk.yummy.tv.core.network.yani.YaniClientProvider
import su.afk.yummy.tv.core.preferences.auth.InMemoryDesktopSecretStore
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.data.library.repository.AnimeListFiles
import su.afk.yummy.tv.domain.account.repository.LocalAuthRepository
import su.afk.yummy.tv.domain.library.repository.AnimeListTransferRepository
import su.afk.yummy.tv.domain.settings.repository.ClientPreferencesRepository
import su.afk.yummy.tv.domain.settings.repository.ClientSettingsRepository
import su.afk.yummy.tv.domain.update.usecase.GetAppReleaseHistoryUseCase
import su.afk.yummy.tv.domain.videodownload.repository.DownloadExportRepository
import su.afk.yummy.tv.feature.account.account.AccountViewModel
import su.afk.yummy.tv.feature.account.chooser.AccountChooserViewModel
import su.afk.yummy.tv.feature.account.friends.FriendsViewModel
import su.afk.yummy.tv.feature.account.localauth.LocalAuthViewModel
import su.afk.yummy.tv.feature.account.mysubscriptions.MySubscriptionsViewModel
import su.afk.yummy.tv.feature.account.notifications.NotificationsViewModel
import su.afk.yummy.tv.feature.account.passwordreset.PasswordResetViewModel
import su.afk.yummy.tv.feature.account.profileedit.ProfileEditViewModel
import su.afk.yummy.tv.feature.account.registration.RegistrationViewModel
import su.afk.yummy.tv.feature.account.userprofile.UserProfileResolverViewModel
import su.afk.yummy.tv.feature.account.userprofile.UserProfileViewModel
import su.afk.yummy.tv.feature.account.usersearch.UserSearchViewModel
import su.afk.yummy.tv.feature.bloggers.IBloggerVideosNavigator
import su.afk.yummy.tv.feature.bloggers.details.BloggerDetailsViewModel
import su.afk.yummy.tv.feature.bloggers.list.BloggerVideosListViewModel
import su.afk.yummy.tv.feature.bloggers.navigator.BloggerDetailsDestination
import su.afk.yummy.tv.feature.bloggers.navigator.BloggerVideoDetailsDestination
import su.afk.yummy.tv.feature.bloggers.navigator.BloggerVideosDestination
import su.afk.yummy.tv.feature.bloggers.video.BloggerVideoDetailsViewModel
import su.afk.yummy.tv.feature.catalog.CatalogViewModel
import su.afk.yummy.tv.feature.comments.CommentsViewModel
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.details.details.DetailsViewModel
import su.afk.yummy.tv.feature.details.episodes.EpisodesViewModel
import su.afk.yummy.tv.feature.details.navigator.DetailsRelationDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsRelationKind
import su.afk.yummy.tv.feature.details.navigator.DetailsScreenshotsDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsSimilarDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsSubscriptionsDestination
import su.afk.yummy.tv.feature.details.navigator.DetailsViewingOrderDestination
import su.afk.yummy.tv.feature.details.relation.RelationViewModel
import su.afk.yummy.tv.feature.details.screenshots.ScreenshotsViewModel
import su.afk.yummy.tv.feature.details.similar.SimilarViewModel
import su.afk.yummy.tv.feature.details.sitelink.DetailsSiteLinkViewModel
import su.afk.yummy.tv.feature.details.subscriptions.SubscriptionsViewModel
import su.afk.yummy.tv.feature.details.viewingorder.ViewingOrderViewModel
import su.afk.yummy.tv.feature.faq.FaqViewModel
import su.afk.yummy.tv.feature.faq.IFaqNavigator
import su.afk.yummy.tv.feature.faq.navigator.FaqDestination
import su.afk.yummy.tv.feature.glossary.GlossaryViewModel
import su.afk.yummy.tv.feature.glossary.IGlossaryNavigator
import su.afk.yummy.tv.feature.glossary.navigator.GlossaryDestination
import su.afk.yummy.tv.feature.home.HomeViewModel
import su.afk.yummy.tv.feature.home.recommendations.HomeRecommendationsViewModel
import su.afk.yummy.tv.feature.library.LibraryViewModel
import su.afk.yummy.tv.feature.library.transfer.ListTransferViewModel
import su.afk.yummy.tv.feature.main.MainViewModel
import su.afk.yummy.tv.feature.main.desktop.handler.DesktopEpisodeNoticeHandler
import su.afk.yummy.tv.feature.main.ui.desktop.navigation.DesktopNavigationHolder
import su.afk.yummy.tv.feature.messages.chat.ChatViewModel
import su.afk.yummy.tv.feature.messages.dialogs.DialogsViewModel
import su.afk.yummy.tv.feature.pages.ISitePagesNavigator
import su.afk.yummy.tv.feature.pages.SitePagesViewModel
import su.afk.yummy.tv.feature.pages.navigator.SitePagesDestination
import su.afk.yummy.tv.feature.player.PlayerViewModel
import su.afk.yummy.tv.feature.player.navigator.PlayerDestination
import su.afk.yummy.tv.feature.posts.IPostsNavigator
import su.afk.yummy.tv.feature.posts.details.PostDetailsViewModel
import su.afk.yummy.tv.feature.posts.list.PostsListViewModel
import su.afk.yummy.tv.feature.posts.navigator.PostDetailsDestination
import su.afk.yummy.tv.feature.reviews.IReviewsNavigator
import su.afk.yummy.tv.feature.reviews.details.ReviewDetailsViewModel
import su.afk.yummy.tv.feature.reviews.list.ReviewsListViewModel
import su.afk.yummy.tv.feature.reviews.navigator.ReviewDetailsDestination
import su.afk.yummy.tv.feature.schedule.ScheduleViewModel
import su.afk.yummy.tv.feature.settings.ClientSettingsViewModel
import su.afk.yummy.tv.feature.settings.SettingsViewModel
import su.afk.yummy.tv.feature.watchlater.WatchLaterViewModel
import su.afk.yummy.tv.testing.checkSharedGraph
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame

class DesktopModulesTest {

    @Test
    fun desktopKoinGraphResolvesAllSharedViewModelsAndServicesWithoutOverrides() {
        val dir = Files.createTempDirectory("yummy-desktop-koin-test")
        val app = koinApplication {
            allowOverride(false)
            modules(
                desktopMainArchitectureModules(
                    downloadDirectory = dir.resolve("downloads").toFile(),
                    settingsPath = dir.resolve("app_settings.preferences_pb").toAbsolutePath().toString().toPath(),
                    dbFile = dir.resolve("cache.db").toFile(),
                    searchHistoryPath = dir.resolve(
                        "search_history.preferences_pb",
                    ).toAbsolutePath().toString().toPath(),
                    appDirectories = AppDirectories(dir.resolve("app").toFile(), dir.resolve("cache").toFile()),
                    secretStore = InMemoryDesktopSecretStore(),
                    env = { null },
                ),
            )
        }
        try {
            app.koin.checkSharedGraph { get<DesktopNavigationHolder>() }
            val playerFactory = app.koin.get<PlayerViewModel.Factory>()
            assertNotNull(
                playerFactory.create(
                    PlayerDestination(
                        iframeUrl = "",
                        animeTitle = "",
                        episode = "",
                        playerName = "",
                    ),
                ),
            )
            assertNotNull(app.koin.get<YaniClientProvider>())
            assertNotNull(app.koin.get<PendingMutationFlusher>())
            assertNotNull(app.koin.get<MainViewModel>())
            val clientSettings = app.koin.get<ClientSettingsRepository>()
            val settings = app.koin.get<ClientSettingsViewModel>()
            assertNotNull(app.koin.get<SettingsStore>())
            assertNotNull(app.koin.get<SettingsViewModel>())
            assertNotNull(app.koin.get<MySubscriptionsViewModel>())
            assertNotNull(app.koin.get<GlossaryViewModel>())
            assertNotNull(app.koin.get<ListTransferViewModel> { parametersOf({ Unit }) })
            assertNotNull(app.koin.get<DownloadExportRepository>())
            assertNotNull(app.koin.get<DialogsViewModel>())
            assertNotNull(app.koin.get<ChatViewModel.Factory>())
            assertNotSame(settings, app.koin.get<ClientSettingsViewModel>())
            clientSettings.update { copy(theme = "themeLight") }
            val preferences = app.koin.get<ClientPreferencesRepository>()
            runBlocking {
                assertEquals(BackgroundStyle.LIGHT, preferences.read().background)
                preferences.update(background = BackgroundStyle.DARK)
                app.koin.get<ClientSettingsRepository>().update { copy(cardSize = 176) }
                assertEquals(BackgroundStyle.DARK, preferences.read().background)
                withTimeout(5_000) {
                    val updated = clientSettings.state.first { it.theme == "themeDark" && it.cardSize == 176 }
                    assertEquals(updated, settings.state.first { it.draft == updated }.draft)
                }
            }
            assertEquals("themeDark", clientSettings.state.value.theme)
            assertEquals(clientSettings.state.value, app.koin.get<ClientSettingsViewModel>().state.value.draft)
            assertNotNull(app.koin.get<HomeViewModel>())
            assertNotNull(app.koin.get<HomeRecommendationsViewModel>())
            assertNotNull(app.koin.get<CatalogViewModel>())
            assertNotNull(app.koin.get<LibraryViewModel>())
            assertNotNull(app.koin.get<AnimeListFiles>())
            assertNotNull(app.koin.get<AnimeListTransferRepository>())
            assertNotNull(app.koin.get<ScheduleViewModel>())
            assertNotNull(app.koin.get<FaqViewModel>())
            assertNotNull(app.koin.get<SitePagesViewModel>())
            assertEquals(SitePagesDestination, app.koin.get<ISitePagesNavigator>().pages())
            assertEquals(FaqDestination, app.koin.get<IFaqNavigator>().getFaqDest())
            assertEquals(GlossaryDestination, app.koin.get<IGlossaryNavigator>().getGlossaryDest())
            assertNotNull(app.koin.get<WatchLaterViewModel>())
            assertNotNull(app.koin.get<AccountViewModel>())
            assertNotNull(app.koin.get<AccountChooserViewModel>())
            assertNotNull(app.koin.get<GetAppReleaseHistoryUseCase>())
            assertNotNull(app.koin.get<EpisodesViewModel.Factory>())
            assertNotNull(app.koin.get<DesktopEpisodeNoticeHandler>())
            assertNotNull(app.koin.get<LocalAuthRepository>())
            assertNotNull(app.koin.get<LocalAuthViewModel>())
            assertNotNull(app.koin.get<NotificationsViewModel>())
            assertNotNull(app.koin.get<UserSearchViewModel>())
            assertNotNull(app.koin.get<UserProfileViewModel.Factory>())
            assertNotNull(app.koin.get<UserProfileResolverViewModel> { parametersOf("sandy") })
            assertNotNull(app.koin.get<FriendsViewModel.Factory>())
            assertNotNull(app.koin.get<PasswordResetViewModel>())
            assertNotNull(app.koin.get<ProfileEditViewModel>())
            assertNotNull(app.koin.get<RegistrationViewModel>())
            assertNotNull(app.koin.get<DetailsViewModel.Factory>())
            assertNotNull(app.koin.get<ScreenshotsViewModel.Factory>())
            assertNotNull(app.koin.get<SubscriptionsViewModel.Factory>())
            assertNotNull(app.koin.get<ViewingOrderViewModel.Factory>())
            assertNotNull(app.koin.get<SimilarViewModel.Factory>())
            assertNotNull(app.koin.get<RelationViewModel.Factory>())
            val holder = app.koin.get<DesktopNavigationHolder>()
            assertEquals(23, holder.registrars.size)
            assertEquals(
                DetailsRelationDestination(DetailsRelationKind.STUDIO, 7, "studio"),
                app.koin.get<IDetailsNavigator>().getRelationDest(DetailsRelationKind.STUDIO, 7, "studio"),
            )
            assertNotNull(app.koin.get<DetailsSiteLinkViewModel.Factory>())
            assertEquals(DetailsSimilarDestination(42), app.koin.get<IDetailsNavigator>().getSimilarDest(42))
            assertEquals(DetailsViewingOrderDestination(42), app.koin.get<IDetailsNavigator>().getViewingOrderDest(42))
            assertEquals(
                DetailsSubscriptionsDestination(42),
                app.koin.get<IDetailsNavigator>().getSubscriptionsDest(42),
            )
            assertEquals(DetailsScreenshotsDestination(42), app.koin.get<IDetailsNavigator>().getScreenshotsDest(42))
            assertNotNull(app.koin.get<CommentsViewModel.Factory>())
            assertNotNull(app.koin.get<ReviewsListViewModel.Factory>())
            assertNotNull(app.koin.get<ReviewDetailsViewModel.Factory>())
            assertEquals(ReviewDetailsDestination(77), app.koin.get<IReviewsNavigator>().details(77))
            assertNotNull(app.koin.get<PostsListViewModel>())
            assertNotNull(app.koin.get<PostDetailsViewModel.Factory>())
            assertEquals(PostDetailsDestination(15), app.koin.get<IPostsNavigator>().details(15))
            assertNotNull(app.koin.get<BloggerVideosListViewModel.Factory>())
            assertNotNull(app.koin.get<BloggerDetailsViewModel.Factory>())
            assertNotNull(app.koin.get<BloggerVideoDetailsViewModel.Factory>())
            assertEquals(BloggerVideosDestination(), app.koin.get<IBloggerVideosNavigator>().feed())
            assertEquals(BloggerVideosDestination(31), app.koin.get<IBloggerVideosNavigator>().anime(31))
            assertEquals(BloggerDetailsDestination(8), app.koin.get<IBloggerVideosNavigator>().blogger(8))
            assertEquals(BloggerVideoDetailsDestination(101), app.koin.get<IBloggerVideosNavigator>().video(101))
        } finally {
            app.close()
            dir.toFile().deleteRecursively()
        }
    }
}
