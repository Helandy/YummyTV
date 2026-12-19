package su.afk.yummy.tv.feature.main.desktop.navigation

import org.koin.dsl.onClose
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import su.afk.yummy.tv.feature.main.desktop.image.DesktopImageSaver
import kotlin.test.assertNotNull
import su.afk.yummy.tv.feature.commonscreen.navigator.IImageViewNavigator
import kotlin.test.Test
import kotlin.test.assertEquals

class DesktopImageKoinTest {
    @Test fun sharedImageNavigatorIsBoundToDesktopDestination() {
        val app = koinApplication { modules(desktopNavigationModule()) }
        try {
            val navigator = app.koin.get<IImageViewNavigator>()
            assertEquals(DesktopNavKey.ImageView(listOf("one", "two"), 1), navigator("two", listOf("one", "two")))
        } finally { app.close() }
    }

    @Test fun imageSaverResolvesFromSharedClient() {
        val app = koinApplication {
            modules(desktopNavigationModule(), module { single { HttpClient(CIO) } onClose { it?.close() } })
        }
        try { assertNotNull(app.koin.get<DesktopImageSaver>()) } finally { app.close() }
    }

}
