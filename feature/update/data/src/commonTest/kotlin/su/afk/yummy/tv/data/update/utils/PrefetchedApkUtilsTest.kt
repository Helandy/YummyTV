package su.afk.yummy.tv.data.update.utils

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PrefetchedApkUtilsTest {
    @Test
    fun matchesStableAndPrereleaseVersions() {
        assertTrue(matchesReleaseVersion("2.1", "2.1"))
        assertTrue(matchesReleaseVersion("2.1", "2.1-beta"))
        assertTrue(matchesReleaseVersion("2.1-beta", "2.1-beta"))
        assertTrue(matchesReleaseVersion(" 2.1 ", "2.1-beta"))
    }

    @Test
    fun rejectsMismatchedOrNullVersions() {
        assertFalse(matchesReleaseVersion("2.1-beta", "2.1"))
        assertFalse(matchesReleaseVersion("2.0", "2.1-beta"))
        assertFalse(matchesReleaseVersion("2.2", "2.1"))
        assertFalse(matchesReleaseVersion(null, "2.1-beta"))
    }
}
