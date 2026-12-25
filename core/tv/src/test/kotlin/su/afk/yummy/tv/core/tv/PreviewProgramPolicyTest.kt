package su.afk.yummy.tv.core.tv

import org.junit.Assert.assertEquals
import org.junit.Test

class PreviewProgramPolicyTest {
    @Test
    fun obsoleteAndDuplicateRowsAreRemovedOnlyAfterSuccessfulUpdate() {
        assertEquals(listOf(10L, 12L), obsoletePreviewRows(listOf(10L, 11L, 12L), setOf(11L), true))
        assertEquals(emptyList<Long>(), obsoletePreviewRows(listOf(10L, 11L, 12L), setOf(11L), false))
    }

    @Test
    fun sharedArtworkRemainsProtectedUntilEveryRowReleasesIt() {
        val refs = ActivePreviewArtwork(mapOf(10L to "old", 11L to "old", 12L to "stale"))
        refs.replace(10L, "new")
        refs.addInserted("inserted")
        assertEquals(setOf("old", "new", "stale", "inserted"), refs.protectedNames())
        refs.replace(11L, "another")
        assertEquals(setOf("new", "another", "stale", "inserted"), refs.protectedNames())
    }
}
