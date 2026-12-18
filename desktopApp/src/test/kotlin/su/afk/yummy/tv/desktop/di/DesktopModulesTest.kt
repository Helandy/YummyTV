package su.afk.yummy.tv.desktop.di

import okio.Path.Companion.toPath
import org.koin.dsl.koinApplication
import su.afk.yummy.tv.core.model.mutation.PendingMutationFlusher
import su.afk.yummy.tv.core.network.yani.YaniClientProvider
import su.afk.yummy.tv.core.preferences.auth.InMemoryDesktopSecretStore
import su.afk.yummy.tv.feature.account.account.AccountViewModel
import su.afk.yummy.tv.feature.catalog.CatalogViewModel
import su.afk.yummy.tv.feature.comments.CommentsViewModel
import su.afk.yummy.tv.feature.details.details.DetailsViewModel
import su.afk.yummy.tv.feature.home.HomeViewModel
import su.afk.yummy.tv.feature.library.LibraryViewModel
import su.afk.yummy.tv.feature.main.desktop.DesktopWindowViewModel
import su.afk.yummy.tv.feature.reviews.list.ReviewsListViewModel
import su.afk.yummy.tv.feature.schedule.ScheduleViewModel
import su.afk.yummy.tv.feature.settings.ClientSettingsViewModel
import java.nio.file.Files
import kotlin.test.Test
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
            assertNotNull(app.koin.get<YaniClientProvider>())
            assertNotNull(app.koin.get<PendingMutationFlusher>())
            val window = app.koin.get<DesktopWindowViewModel>()
            val settings = app.koin.get<ClientSettingsViewModel>()
            assertNotSame(settings, app.koin.get<ClientSettingsViewModel>())
            window.changeTheme("themeLight")
            kotlin.test.assertEquals("themeLight", window.options.value.theme)
            kotlin.test.assertEquals(window.options.value, app.koin.get<ClientSettingsViewModel>().state.value.draft)
            assertNotNull(app.koin.get<HomeViewModel>())
            assertNotNull(app.koin.get<CatalogViewModel>())
            assertNotNull(app.koin.get<LibraryViewModel>())
            assertNotNull(app.koin.get<ScheduleViewModel>())
            assertNotNull(app.koin.get<AccountViewModel>())
            assertNotNull(app.koin.get<DetailsViewModel.Factory>())
            assertNotNull(app.koin.get<CommentsViewModel.Factory>())
            assertNotNull(app.koin.get<ReviewsListViewModel.Factory>())
        } finally {
            app.close()
            dir.toFile().deleteRecursively()
        }
    }
}
