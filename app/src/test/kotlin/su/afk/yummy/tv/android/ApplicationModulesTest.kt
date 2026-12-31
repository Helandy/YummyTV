package su.afk.yummy.tv.android

import android.content.Context
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.koin.core.qualifier.named
import org.koin.dsl.koinApplication
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.common.coroutines.AppClock
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.core.network.connectivity.NetworkConnectivityMonitor
import su.afk.yummy.tv.core.network.yani.YaniClientProvider
import su.afk.yummy.tv.core.network.yani.YaniMirrorFallback
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.api.YaniAuthPreferences
import su.afk.yummy.tv.core.preferences.settings.AppearanceSettingsStore
import su.afk.yummy.tv.core.preferences.settings.PlayerSettingsStore
import su.afk.yummy.tv.core.storage.account.AccountStorage
import su.afk.yummy.tv.core.storage.anime.AnimeStorage
import su.afk.yummy.tv.core.storage.comments.CommentsStorage
import su.afk.yummy.tv.core.storage.document.DocumentCacheStorage
import su.afk.yummy.tv.core.storage.home.HomeFeedStorage
import su.afk.yummy.tv.core.storage.library.LibraryStorage
import su.afk.yummy.tv.core.storage.outbox.PendingMutationOutbox
import su.afk.yummy.tv.core.storage.schedule.AnimeScheduleStorage
import su.afk.yummy.tv.core.storage.search.SearchStorage
import su.afk.yummy.tv.core.storage.watchprogress.WatchProgressStorage
import su.afk.yummy.tv.data.account.backup.AuthTokenBackup
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.domain.anime.repository.VideoOpenConfirmation
import su.afk.yummy.tv.domain.videodownload.repository.VideoDownloadRepository
import su.afk.yummy.tv.feature.main.ui.mobile.navigation.MobileNavigationHolder
import su.afk.yummy.tv.feature.main.ui.tv.navigation.TvNavigationHolder
import su.afk.yummy.tv.testing.checkSharedGraph

class ApplicationModulesTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun navigationGraphsResolveWithoutOverridingBindings() {
        val app = koinApplication {
            allowOverride(false)
            modules(applicationModules())
        }
        try {
            assertEquals(24, app.koin.get<MobileNavigationHolder>().registrars.size)
            assertEquals(17, app.koin.get<TvNavigationHolder>().registrars.size)
        } finally {
            app.close()
        }
    }

    @Test
    fun sharedRepositoriesResolveWithPlatformBoundariesReplaced() {
        val app = koinApplication {
            allowOverride(false)
            modules(applicationModules())
        }
        try {
            // Реальные регистрации фич. Вместо Android SDK, Room и фонового сервиса — внешние порты.
            with(app.koin) {
                declare<NetworkConnectivityMonitor>(mockk(relaxed = true), allowOverride = true)
                declare<YaniClientProvider>(mockk(relaxed = true), allowOverride = true)
                declare<YaniMirrorFallback>(mockk(relaxed = true), allowOverride = true)
                declare<YaniAccountSettingsStore>(mockk(relaxed = true), allowOverride = true)
                declare<YaniAuthPreferences>(mockk(relaxed = true), allowOverride = true)
                declare<AccountStorage>(mockk(relaxed = true), allowOverride = true)
                declare<AnimeStorage>(mockk(relaxed = true), allowOverride = true)
                declare<CommentsStorage>(mockk(relaxed = true), allowOverride = true)
                declare<DocumentCacheStorage>(mockk(relaxed = true), allowOverride = true)
                declare<HomeFeedStorage>(mockk(relaxed = true), allowOverride = true)
                declare<LibraryStorage>(mockk(relaxed = true), allowOverride = true)
                declare<AnimeScheduleStorage>(mockk(relaxed = true), allowOverride = true)
                declare<SearchStorage>(mockk(relaxed = true), allowOverride = true)
                declare<WatchProgressStorage>(mockk(relaxed = true), allowOverride = true)
                declare<AppClock>(mockk(relaxed = true), allowOverride = true)
                declare<AnalyticsTracker>(mockk(relaxed = true), allowOverride = true)
                val context = mockk<Context>(relaxed = true)
                every { context.filesDir } returns temporaryFolder.newFolder("files")
                every { context.cacheDir } returns temporaryFolder.newFolder("cache")
                every { context.applicationContext } returns context
                declare(context, allowOverride = true)
                declare<su.afk.yummy.tv.core.utils.logging.AppLogRecordingSettings>(
                    mockk(relaxed = true),
                    allowOverride = true,
                )
                declare<StringProvider>(mockk(relaxed = true), allowOverride = true)
                declare<PlayerSettingsStore>(mockk(relaxed = true), allowOverride = true)
                declare<AppearanceSettingsStore>(mockk(relaxed = true), allowOverride = true)
                declare<AuthTokenBackup>(mockk(relaxed = true), allowOverride = true)
                declare<PendingMutationOutbox>(mockk(relaxed = true), allowOverride = true)
                declare<VideoDownloadRepository>(mockk(relaxed = true), allowOverride = true)
                declare(CoroutineScope(Dispatchers.IO), qualifier = named("IoApplicationScope"), allowOverride = true)
                checkSharedGraph()
                val confirmations = getAll<VideoOpenConfirmation>().toSet()
                val sources = getAll<ExtraVideoRepository>()
                assertEquals(sources.filterIsInstance<VideoOpenConfirmation>().toSet(), confirmations)
                assertEquals(confirmations, getAll<VideoOpenConfirmation>().toSet())
            }
        } finally {
            app.close()
        }
    }
}
