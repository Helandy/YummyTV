package su.afk.yummy.tv.feature.details.ui.desktop.utils

import kotlin.test.Test
import kotlin.test.assertEquals

class EpisodeJumpTest {
    @Test fun followsMovedSection() {
        assertEquals(9, episodeJumpListIndex(listOf("01", "02"), "2", 7))
        assertEquals(7, episodeJumpListIndex(emptyList(), null, 7))
    }

    @Test fun findsNormalizedEpisodesAfterHeaders() {
        assertEquals(4, episodeJumpListIndex(listOf("10", "01", "2"), "1"))
        assertEquals(3, episodeJumpListIndex(listOf(" OVA 1 "), "ova 1"))
    }

    @Test fun missingOrBlankEpisodeFallsBackToHeading() {
        assertEquals(2, episodeJumpListIndex(listOf("1"), "20"))
        assertEquals(2, episodeJumpListIndex(listOf("1"), null))
        assertEquals(2, episodeJumpListIndex(listOf("1"), "  "))
        assertEquals(2, episodeJumpListIndex(emptyList(), "1"))
    }
}
