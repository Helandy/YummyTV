package su.afk.yummy.tv.source.yummyplayer.data.extractor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import su.afk.yummy.tv.core.testing.BaseUnitTest

class YummyPlayerMpdUtilsTest : BaseUnitTest() {

    @Test
    fun `extractVideoHeights returns distinct sorted heights`() {
        assertEquals(listOf(480, 720, 1080), YummyPlayerMpdUtils.extractVideoHeights(YummyPlayerTestData.SAMPLE_MPD))
    }

    @Test
    fun `filterAudioByAlias keeps only matched audio AdaptationSet and marks it main`() {
        val filtered = YummyPlayerMpdUtils.filterAudioByAlias(YummyPlayerTestData.SAMPLE_MPD, "a175")

        assertTrue(filtered.contains("""value="alias:a175""""))
        assertTrue(filtered.contains("""value="main""""))
        assertFalse(filtered.contains("""value="alias:original""""))
        assertFalse(filtered.contains("""value="alias:8ca4""""))
        assertTrue(filtered.contains("""contentType="video""""))
        assertTrue(filtered.contains("""contentType="text""""))
    }

    @Test
    fun `filterAudioByAlias does not duplicate main role when already present`() {
        val filtered = YummyPlayerMpdUtils.filterAudioByAlias(YummyPlayerTestData.SAMPLE_MPD, "original")

        assertTrue(filtered.contains("""value="alias:original""""))
        assertFalse(filtered.contains("""value="alias:a175""""))
        assertEquals(1, Regex("""value="main"""").findAll(filtered).count())
    }

    @Test
    fun `filterAudioByAlias returns original MPD when alias is null or unknown`() {
        assertEquals(
            YummyPlayerTestData.SAMPLE_MPD,
            YummyPlayerMpdUtils.filterAudioByAlias(YummyPlayerTestData.SAMPLE_MPD, null),
        )
        assertEquals(
            YummyPlayerTestData.SAMPLE_MPD,
            YummyPlayerMpdUtils.filterAudioByAlias(YummyPlayerTestData.SAMPLE_MPD, "nonexistent"),
        )
    }

    @Test
    fun `filterVideoByHeight keeps only requested video representation`() {
        val filtered = YummyPlayerMpdUtils.filterVideoByHeight(YummyPlayerTestData.SAMPLE_MPD, 720)

        assertTrue(filtered.contains("""height="720""""))
        assertFalse(filtered.contains("""height="480""""))
        assertFalse(filtered.contains("""height="1080""""))
        assertTrue(filtered.contains("""contentType="audio""""))
    }

    @Test
    fun `filterVideoByHeight returns original MPD when height is null or absent`() {
        assertEquals(
            YummyPlayerTestData.SAMPLE_MPD,
            YummyPlayerMpdUtils.filterVideoByHeight(YummyPlayerTestData.SAMPLE_MPD, null),
        )
        assertEquals(
            YummyPlayerTestData.SAMPLE_MPD,
            YummyPlayerMpdUtils.filterVideoByHeight(YummyPlayerTestData.SAMPLE_MPD, 2160),
        )
    }
}
