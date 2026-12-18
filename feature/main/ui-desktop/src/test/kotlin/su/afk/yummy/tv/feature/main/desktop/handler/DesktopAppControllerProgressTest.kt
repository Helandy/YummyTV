package su.afk.yummy.tv.feature.main.desktop.handler

import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.feature.main.desktop.model.DesktopAnimeDestination
import su.afk.yummy.tv.feature.main.desktop.navigation.DesktopNavKey
import java.util.prefs.Preferences
import kotlin.test.Test
import kotlin.test.assertEquals

class DesktopAppControllerProgressTest {
    @Test
    fun detailsPlaybackPassesMetadataBeforeClearingDetails() {
        val prefs = Preferences.userRoot().node("su/afk/yummy/tests/progress-controller")
        try {
            var opened: DesktopNavKey.Player? = null
            val controller = DesktopAppController({ opened = it }, prefs)
            controller.openDetails(DesktopAnimeDestination(42, "fallback", "fallback-poster"))
            controller.playVideo(
                AnimeVideo(id = 7, episode = "3", dubbing = "dub", player = "player", playerId = null,
                    iframeUrl = "https://example.org/3", durationSeconds = null),
                title = "Full title", posterUrl = "poster",
            )
            assertEquals(
                DesktopNavKey.Player("https://example.org/3", animeId = 42, episode = "3", videoId = 7,
                    animeTitle = "Full title", posterUrl = "poster", playerName = "player", dubbing = "dub"),
                opened,
            )
            controller.openLocalFile("file:///movie.mp4")
            assertEquals(DesktopNavKey.Player("file:///movie.mp4"), opened)
        } finally { prefs.removeNode() }
    }
}
