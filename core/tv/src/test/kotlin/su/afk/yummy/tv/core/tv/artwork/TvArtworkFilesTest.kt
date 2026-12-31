package su.afk.yummy.tv.core.tv.artwork

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class TvArtworkFilesTest {
    @get:Rule val temp = TemporaryFolder()

    @Test
    fun detectsBytesNotFilenameOrHeader() {
        assertEquals("jpg", imageKind(byteArrayOf(0xff.toByte(), 0xd8.toByte(), 0xff.toByte())))
        assertEquals("png", imageKind(byteArrayOf(0x89.toByte(), 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a)))
        assertEquals("webp", imageKind("RIFF1234WEBP".toByteArray()))
        assertEquals("avif", imageKind("1234ftypmif11234avif".toByteArray()))
        assertNull(imageKind("not an image".toByteArray()))
    }

    @Test
    fun lossyCacheUsesANewNamespaceWithoutChangingProviderFilenameFormat() {
        val url = "https://example.org/poster.avif"
        val key = artworkCacheKey(url)
        assertEquals(key, artworkCacheKey(url))
        assertFalse(key == digest(url.toByteArray(Charsets.UTF_8)))
        assertTrue(ARTWORK_NAME.matches(key + "-" + digest("poster".toByteArray()) + ".webp"))
    }

    @Test
    fun rejectsPathsAndNamesOutsideDedicatedCache() {
        val valid = "a".repeat(64) + "-" + "b".repeat(64) + ".webp"
        assertTrue(ARTWORK_NAME.matches(valid))
        assertFalse(ARTWORK_NAME.matches("../$valid"))
        assertFalse(ARTWORK_NAME.matches(valid + "/other"))
        assertFalse(ARTWORK_NAME.matches("a".repeat(64) + ".webp"))
    }

    @Test
    fun limitEvictsOldInactiveFileButNeverProtectedFile() {
        val dir = temp.newFolder()
        val protected = create(dir, 'a', 6, 2)
        val inactive = create(dir, 'b', 4, 1)
        assertTrue(makeRoom(dir, 4, setOf(protected.name), 10))
        assertTrue(protected.exists())
        assertFalse(inactive.exists())
        assertFalse(makeRoom(dir, 5, setOf(protected.name), 10))
        assertTrue(protected.exists())
    }

    @Test
    fun oversizedFileIsRejectedWithoutRemovingExistingEntries() {
        val dir = temp.newFolder()
        val existing = create(dir, 'a', 1, 1)
        assertFalse(makeRoom(dir, 11, emptySet(), 10))
        assertTrue(existing.exists())
    }

    private fun create(
        dir: File,
        char: Char,
        size: Int,
        time: Long,
    ): File = File(dir, char.toString().repeat(64) + "-" + "b".repeat(64) + ".webp").apply {
        writeBytes(ByteArray(size))
        setLastModified(time * 1000)
    }
}
