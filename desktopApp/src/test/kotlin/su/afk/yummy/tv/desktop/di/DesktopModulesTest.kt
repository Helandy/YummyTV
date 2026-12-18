package su.afk.yummy.tv.desktop.di

import kotlinx.coroutines.runBlocking
import okio.Path.Companion.toPath
import org.koin.dsl.koinApplication
import su.afk.yummy.tv.core.model.mutation.PendingMutationFlusher
import su.afk.yummy.tv.core.model.settings.BackgroundStyle
import su.afk.yummy.tv.core.network.yani.YaniClientProvider
import su.afk.yummy.tv.core.preferences.auth.InMemoryDesktopSecretStore
import su.afk.yummy.tv.domain.settings.repository.ClientPreferencesRepository
import su.afk.yummy.tv.domain.settings.repository.ClientSettingsRepository
import su.afk.yummy.tv.feature.account.account.AccountViewModel
import su.afk.yummy.tv.feature.catalog.CatalogViewModel
import su.afk.yummy.tv.feature.comments.CommentsViewModel
import su.afk.yummy.tv.feature.details.details.DetailsViewModel
import su.afk.yummy.tv.feature.details.screenshots.ScreenshotsViewModel
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.details.viewingorder.ViewingOrderViewModel
import su.afk.yummy.tv.feature.details.subscriptions.SubscriptionsViewModel
import su.afk.yummy.tv.feature.main.desktop.navigation.DesktopNavKey
import su.afk.yummy.tv.feature.faq.FaqViewModel
import su.afk.yummy.tv.feature.faq.IFaqNavigator
import su.afk.yummy.tv.feature.faq.navigator.FaqDestination
import su.afk.yummy.tv.feature.pages.SitePagesViewModel
import su.afk.yummy.tv.feature.pages.ISitePagesNavigator
import su.afk.yummy.tv.feature.pages.navigator.SitePagesDestination
import su.afk.yummy.tv.feature.home.HomeViewModel
import su.afk.yummy.tv.feature.library.LibraryViewModel
import su.afk.yummy.tv.feature.main.desktop.DesktopWindowViewModel
import su.afk.yummy.tv.feature.reviews.list.ReviewsListViewModel
import su.afk.yummy.tv.feature.schedule.ScheduleViewModel
import su.afk.yummy.tv.feature.settings.ClientSettingsViewModel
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
                    searchHistoryPath = dir.resolve("search_history.preferences_pb").toAbsolutePath().toString().toPath(),
                    secretStore = InMemoryDesktopSecretStore(),
                    env = { null },
                ),
            )
        }
        try {
            app.koin.checkSharedGraph()
            assertNotNull(app.koin.get<YaniClientProvider>())
            assertNotNull(app.koin.get<PendingMutationFlusher>())
            val window = app.koin.get<DesktopWindowViewModel>()
            val settings = app.koin.get<ClientSettingsViewModel>()
            assertNotSame(settings, app.koin.get<ClientSettingsViewModel>())
            window.changeTheme("themeLight")
            val preferences = app.koin.get<ClientPreferencesRepository>()
            runBlocking {
                assertEquals(BackgroundStyle.LIGHT, preferences.read().background)
                preferences.update(background = BackgroundStyle.DARK)
                app.koin.get<ClientSettingsRepository>().update { copy(cardSize = 176) }
                assertEquals(BackgroundStyle.DARK, preferences.read().background)
            }
            assertEquals("themeLight", window.options.value.theme)
            assertEquals(window.options.value, app.koin.get<ClientSettingsViewModel>().state.value.draft)
            assertNotNull(app.koin.get<HomeViewModel>())
            assertNotNull(app.koin.get<CatalogViewModel>())
            assertNotNull(app.koin.get<LibraryViewModel>())
            assertNotNull(app.koin.get<ScheduleViewModel>())
            assertNotNull(app.koin.get<FaqViewModel>())
            assertNotNull(app.koin.get<SitePagesViewModel>())
            assertEquals(SitePagesDestination, app.koin.get<ISitePagesNavigator>().pages())
            assertEquals(FaqDestination, app.koin.get<IFaqNavigator>().getFaqDest())
            assertNotNull(app.koin.get<WatchLaterViewModel>())
            assertNotNull(app.koin.get<AccountViewModel>())
            assertNotNull(app.koin.get<DetailsViewModel.Factory>())
            assertNotNull(app.koin.get<ScreenshotsViewModel.Factory>())
            assertNotNull(app.koin.get<SubscriptionsViewModel.Factory>())
            assertNotNull(app.koin.get<ViewingOrderViewModel.Factory>())
            assertEquals(DesktopNavKey.ViewingOrder(42), app.koin.get<IDetailsNavigator>().getViewingOrderDest(42))
            assertEquals(DesktopNavKey.Subscriptions(42), app.koin.get<IDetailsNavigator>().getSubscriptionsDest(42))
            assertEquals(DesktopNavKey.Screenshots(42), app.koin.get<IDetailsNavigator>().getScreenshotsDest(42))
            assertNotNull(app.koin.get<CommentsViewModel.Factory>())
            assertNotNull(app.koin.get<ReviewsListViewModel.Factory>())
        } finally {
            app.close()
            dir.toFile().deleteRecursively()
        }
    }
}
