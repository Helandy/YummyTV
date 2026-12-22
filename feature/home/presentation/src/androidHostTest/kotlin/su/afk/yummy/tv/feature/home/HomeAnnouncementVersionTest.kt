package su.afk.yummy.tv.feature.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import su.afk.yummy.tv.feature.home.utils.matchesAnnouncementVersion

class HomeAnnouncementVersionTest {
    @Test
    fun `operators match below equal and above the threshold`() {
        val expectedByOperator = mapOf(
            "<" to listOf(true, false, false),
            "<=" to listOf(true, true, false),
            "=" to listOf(false, true, false),
            ">=" to listOf(false, true, true),
            ">" to listOf(false, false, true),
        )

        expectedByOperator.forEach { (operator, expected) ->
            val rule = "$operator 1.31.0"
            val versions = listOf("1.30.0", "1.31.0", "1.32.0")
            assertEquals(rule, expected, versions.map { matchesAnnouncementVersion(it, rule) })
        }
    }

    @Test
    fun `numeric components and beta suffix follow the update version order`() {
        assertTrue(matchesAnnouncementVersion("1.9.0", "< 1.10.0"))
        assertTrue(matchesAnnouncementVersion("1.31.0-beta", "< 1.31.0"))
        assertTrue(matchesAnnouncementVersion("1.31.0.2-beta", "> 1.31.0"))
        assertTrue(matchesAnnouncementVersion("1.31", "= 1.31.0"))
    }

    @Test
    fun `invalid versions and rules never match`() {
        listOf("", "1.31.0", "== 1.31.0", "< 1..31", ">= typo", "< 99999999999", "> 1.0-beta-x")
            .forEach { rule -> assertFalse(rule, matchesAnnouncementVersion("1.31.0", rule)) }

        assertFalse(matchesAnnouncementVersion("", "< 1.31.0"))
        assertFalse(matchesAnnouncementVersion("1.x", "< 1.31.0"))
    }
}
