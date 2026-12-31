package su.afk.yummy.tv.source.availability.data.repository

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import su.afk.yummy.tv.core.network.yummy.StaticMirrorAvailabilitySource
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.source.availability.domain.model.AvailabilityLookup
import java.util.concurrent.atomic.AtomicInteger

class AvailabilityRepositoryImplTest : BaseUnitTest() {

    private val lookup = AvailabilityLookup(1, "A", emptyList(), null, null, null)

    @Test
    fun `without static mirror configured, returns empty answer without error`() = runTest {
        val repository = AvailabilityRepositoryImpl(emptySet())

        val answer = repository.find(lookup)

        assertTrue(answer.sources.isEmpty())
        assertTrue(answer.failedSourceIds.isEmpty())
    }

    @Test
    fun `parallel requests for one title make a single static mirror call and cache result`() = runTest {
        val calls = AtomicInteger(0)
        val staticMirror = object : StaticMirrorAvailabilitySource {
            override suspend fun fetchAvailabilityJson(malId: Int): String {
                calls.incrementAndGet()
                return """{"sources":[{"sourceId":"ailiberty","key":"k",""" +
                    """"url":"https://x/k","episodesAvailable":3}],"failed":[]}"""
            }
        }
        val repository = AvailabilityRepositoryImpl(setOf(staticMirror))

        val answers = (1..5).map { async { repository.find(lookup) } }.awaitAll()
        repository.find(lookup)
        repository.find(lookup.copy(malId = 2))

        assertEquals(5, answers.size)
        assertEquals("ailiberty", answers.first().sources.single().sourceId)
        assertEquals(2, calls.get())
    }

    @Test
    fun `enriches animebesst mirrors from static mirror mirrors json when snapshot omits them`() = runTest {
        val staticMirror = object : StaticMirrorAvailabilitySource {
            override suspend fun fetchAvailabilityJson(malId: Int): String =
                """{"sources":[{"sourceId":"animebesst","key":"3333-slug","url":"https://anime1.best/anime1-online/3333-slug.html","episodesAvailable":13}]}"""

            override suspend fun fetchMirrors(): Map<String, List<String>> =
                mapOf("animebesst" to listOf("https://ab2.animebesst.org", "https://ab3.animebesst.org"))
        }
        val repository = AvailabilityRepositoryImpl(setOf(staticMirror))

        val answer = repository.find(lookup)
        assertEquals(
            listOf(
                "https://ab2.animebesst.org/anime1-online/3333-slug.html",
                "https://ab3.animebesst.org/anime1-online/3333-slug.html",
            ),
            answer.sources.single().mirrors,
        )
    }
}
