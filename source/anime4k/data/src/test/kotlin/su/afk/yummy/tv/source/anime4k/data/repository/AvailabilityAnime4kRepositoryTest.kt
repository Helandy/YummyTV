package su.afk.yummy.tv.source.anime4k.data.repository

import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.source.anime4k.domain.model.Anime4kLookup
import su.afk.yummy.tv.source.anime4k.domain.model.Anime4kTarget
import su.afk.yummy.tv.source.availability.domain.model.AvailabilityAnswer
import su.afk.yummy.tv.source.availability.domain.model.SourceAvailability
import su.afk.yummy.tv.source.availability.domain.model.SourceEpisode
import su.afk.yummy.tv.source.availability.domain.model.SourceFile
import su.afk.yummy.tv.source.availability.domain.model.SourceVariant
import su.afk.yummy.tv.source.availability.domain.repository.AvailabilityRepository
import su.afk.yummy.tv.source.availability.domain.usecase.FindSourceAvailabilityUseCase

class AvailabilityAnime4kRepositoryTest : BaseUnitTest() {

    private val availabilityRepo: AvailabilityRepository = mockk()
    private val repository = AvailabilityAnime4kRepository(FindSourceAvailabilityUseCase(availabilityRepo))

    @Test
    fun `maps anime4k availability into title and serves streams from cache and fallback lookup`() = runTest {
        coEvery { availabilityRepo.find(any()) } returns AvailabilityAnswer(
            sources = listOf(
                SourceAvailability(
                    sourceId = "anime4k",
                    key = "52991",
                    url = "https://animelib.org/",
                    episodesAvailable = 1,
                    episodesTotal = null,
                    ongoing = false,
                    qualities = listOf("1080p", "2160p"),
                    variants = listOf(
                        SourceVariant(
                            key = "AniLibria",
                            isDubbing = false,
                            title = "AniLibria",
                            episodes = listOf(
                                SourceEpisode(
                                    number = 1,
                                    durationSec = null,
                                    openingStartSec = null,
                                    openingEndSec = null,
                                    files = listOf(
                                        SourceFile(1080, "https://video.example/1_1080.mp4"),
                                        SourceFile(2160, "https://video.example/1_2160.mp4"),
                                    ),
                                ),
                            ),
                        ),
                    ),
                ),
            ),
            failedSourceIds = emptySet(),
        )

        val title = repository.getTitle(Anime4kLookup(52991, "Фрирен", emptyList(), null, null, null))
        assertNotNull(title)
        assertEquals(1, title!!.episodes.size)
        assertEquals(listOf("AniLibria"), title.episodes.single().dubbings)

        val streams = repository.getStreams(Anime4kTarget(52991, "1", "1", "AniLibria"))
        assertEquals("https://animelib.org/", streams.referer)
        assertEquals(2, streams.files.size)
        assertEquals(2160, streams.files.last().quality)
    }

    @Test
    fun `returns null when s3 availability has no anime4k entry`() = runTest {
        coEvery { availabilityRepo.find(any()) } returns AvailabilityAnswer(emptyList(), emptySet())

        assertNull(repository.getTitle(Anime4kLookup(999, "Missing", emptyList(), null, null, null)))
    }
}
