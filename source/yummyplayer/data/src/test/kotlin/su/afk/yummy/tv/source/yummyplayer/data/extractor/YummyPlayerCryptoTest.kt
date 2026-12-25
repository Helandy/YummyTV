package su.afk.yummy.tv.source.yummyplayer.data.extractor

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import su.afk.yummy.tv.core.testing.BaseUnitTest
import java.security.MessageDigest
import java.util.Base64

class YummyPlayerCryptoTest : BaseUnitTest() {

    @Test
    fun `deriveAesKey computes sha256 with yp-k1 salt and xors upper half`() {
        val raw = ByteArray(32) { i -> (i + 1).toByte() }
        val base64 = Base64.getEncoder().encodeToString(raw)

        val digest = MessageDigest.getInstance("SHA-256").run {
            update(raw, 0, 16)
            update("yp-k1".toByteArray(Charsets.UTF_8))
            digest()
        }
        val expected = ByteArray(16) { i -> (raw[16 + i].toInt() xor digest[i].toInt()).toByte() }

        assertArrayEquals(expected, YummyPlayerCrypto.deriveAesKey(base64))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `deriveAesKey rejects wrong key length`() {
        val shortKey = Base64.getEncoder().encodeToString(ByteArray(16))
        YummyPlayerCrypto.deriveAesKey(shortKey)
    }

    @Test
    fun `stripBmpHeader removes 54 bytes when BM magic present`() {
        val payload = "<MPD/>".toByteArray(Charsets.UTF_8)
        val wrapped = YummyPlayerTestData.wrapBmp(payload)

        assertArrayEquals(payload, YummyPlayerCrypto.stripBmpHeader(wrapped))
    }

    @Test
    fun `stripBmpHeader keeps payload intact without BM magic or when too short`() {
        val plain = "<MPD/>".toByteArray(Charsets.UTF_8)
        assertArrayEquals(plain, YummyPlayerCrypto.stripBmpHeader(plain))

        val nonBmp = ByteArray(64) { 0x11 }
        assertArrayEquals(nonBmp, YummyPlayerCrypto.stripBmpHeader(nonBmp))
    }

    @Test
    fun `decryptSegment decrypts AES-128-CTR payload with 16-byte IV prefix`() {
        val (_, key) = YummyPlayerTestData.sampleKeyPair()
        val plaintext = "ftypiso5-hello-yummyplayer-segment".toByteArray(Charsets.UTF_8)
        val encrypted = YummyPlayerTestData.encryptSegment(plaintext, key)

        assertArrayEquals(plaintext, YummyPlayerCrypto.decryptSegment(encrypted, key))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `decryptSegment rejects buffer without ciphertext bytes`() {
        val (_, key) = YummyPlayerTestData.sampleKeyPair()
        YummyPlayerCrypto.decryptSegment(ByteArray(16), key)
    }

    @Test
    fun `shouldRewriteToBmp, toBmpPath and isEncryptedPath classify paths accurately`() {
        assertTrue(YummyPlayerCrypto.shouldRewriteToBmp("468/1/manifest/abc123/manifest.mpd"))
        assertTrue(YummyPlayerCrypto.shouldRewriteToBmp("468/1/enc/video/eb99/init.m4s"))
        assertTrue(YummyPlayerCrypto.shouldRewriteToBmp("468/1/enc/audio/aa11/00001.m4s"))
        assertFalse(YummyPlayerCrypto.shouldRewriteToBmp("468/1/subtitles/dialogue.ass"))
        assertFalse(YummyPlayerCrypto.shouldRewriteToBmp("468/1/frames/1.avif"))

        assertTrue(YummyPlayerCrypto.isEncryptedPath("468/1/enc/video/eb99/init.m4s"))
        assertTrue(YummyPlayerCrypto.isEncryptedPath("enc/video/eb99/init.m4s"))
        assertFalse(YummyPlayerCrypto.isEncryptedPath("468/1/subtitles/dialogue.ass"))

        assertEquals(
            "468/1/manifest/abc123/manifest.bmp",
            YummyPlayerCrypto.toBmpPath("468/1/manifest/abc123/manifest.mpd"),
        )
        assertEquals(
            "468/1/enc/video/eb99/init.bmp",
            YummyPlayerCrypto.toBmpPath("468/1/enc/video/eb99/init.m4s"),
        )
        assertEquals(
            "468/1/subtitles/dialogue.ass",
            YummyPlayerCrypto.toBmpPath("468/1/subtitles/dialogue.ass"),
        )
    }
}
