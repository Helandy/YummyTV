package su.afk.yummy.tv.feature.main.desktop.navigation

import org.koin.dsl.koinApplication
import su.afk.yummy.tv.feature.player.IPlayerNavigator
import kotlin.test.Test
import kotlin.test.assertEquals

class DesktopResumeNavigationTest {
    @Test
    fun playerDestinationPreservesResumePosition() {
        val app = koinApplication { modules(desktopNavigationModule()) }
        try {
            val navigator = app.koin.get<IPlayerNavigator>()
            val result = navigator.getPlayerDest(
                iframeUrl = "https://example.org/video.mp4",
                animeTitle = "Title", episode = "2", playerName = "Player", resumeFromMs = 123_456,
            )
            assertEquals(
                DesktopNavKey.Player(
                    "https://example.org/video.mp4", 123_456,
                    episode = "2", animeTitle = "Title", playerName = "Player",
                ),
                result,
            )
        } finally { app.close() }
    }
}
