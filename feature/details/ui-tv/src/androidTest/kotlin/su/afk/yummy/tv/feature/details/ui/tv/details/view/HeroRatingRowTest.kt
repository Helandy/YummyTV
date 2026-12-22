package su.afk.yummy.tv.feature.details.ui.tv.details.view

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import su.afk.yummy.tv.core.designsystem.theme.YummyTvTheme
import su.afk.yummy.tv.core.model.anime.AnimeRating

class HeroRatingRowTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun ratingsStayCenteredOnOneLine() {
        val width = mutableStateOf(300.dp)
        val fontScale = mutableStateOf(1f)
        val rating = mutableStateOf(AnimeRating(null, null, null, null, null))
        compose.setContent {
            YummyTvTheme(isTelevision = true) {
                val density = Density(LocalDensity.current.density, fontScale.value)
                CompositionLocalProvider(LocalDensity provides density) {
                    Box(Modifier.width(width.value).testTag("poster")) {
                        HeroRatingRow(rating.value)
                    }
                }
            }
        }

        for (posterWidth in listOf(300.dp, 340.dp)) {
            for (scale in listOf(1f, 1.5f)) {
                for (count in 1..4) {
                    compose.runOnIdle {
                        width.value = posterWidth
                        fontScale.value = scale
                        rating.value = AnimeRating(
                            average = 10.0.takeIf { count == 4 },
                            counters = null,
                            kinopoisk = 10.0,
                            shikimori = 10.0.takeIf { count >= 2 },
                            myAnimeList = 10.0.takeIf { count >= 3 },
                        )
                    }
                    val poster = compose.onNodeWithTag("poster").fetchSemanticsNode().boundsInRoot
                    val labels = compose.onAllNodes(hasText("10.0", substring = true))
                        .fetchSemanticsNodes().map { it.boundsInRoot }.sortedBy { it.left }
                    assertEquals(count, labels.size)
                    labels.forEach {
                        assertTrue(it.width > 0 && it.left >= poster.left - 1 && it.right <= poster.right + 1)
                        assertEquals(poster.center.y, it.center.y, 2f)
                    }
                    assertTrue(labels.zipWithNext().all { (a, b) -> a.right < b.left })
                    // У первой оценки со звездой слева занято ещё 16 dp и отступ 4 dp.
                    val star = if (count == 4) with(compose.density) { 20.dp.toPx() } else 0f
                    val leading = labels.first().left - poster.left
                    val trailing = poster.right - labels.last().right
                    assertEquals((leading - star).coerceAtLeast(0f), trailing, 2f)
                }
            }
        }
    }
}
