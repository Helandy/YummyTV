package su.afk.yummy.tv.data.account.utils

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class IosLocalAuthCryptoTest {
    @Test
    fun aes256GcmMatchesNistSp80038dTestCase13() {
        // NIST SP 800-38D / GCM Test Case 13 (256-bit all-zero key, 96-bit all-zero IV, empty PT)
        val key = ByteArray(32)
        val iv = ByteArray(12)
        val expectedTag = hexToBytes("530f8afbc74536b9a963b4f1c4cb738b")
        val actual = IosLocalAuthCrypto.aesGcmEncrypt(key, iv, ByteArray(0))
        assertContentEquals(expectedTag, actual)
        assertContentEquals(ByteArray(0), IosLocalAuthCrypto.aesGcmDecrypt(key, iv, actual))
    }

    @Test
    fun aes256GcmMatchesNistSp80038dTestCase14() {
        // NIST SP 800-38D / GCM Test Case 14 (256-bit all-zero key, 96-bit all-zero IV, 16-byte all-zero PT)
        val key = ByteArray(32)
        val iv = ByteArray(12)
        val pt = ByteArray(16)
        val expectedCipher = hexToBytes("cea7403d4d606b6e074ec5d3baf39d18")
        val expectedTag = hexToBytes("d0d1c8a799996bf0265b98b5d48ab919")
        val expected = expectedCipher + expectedTag
        val actual = IosLocalAuthCrypto.aesGcmEncrypt(key, iv, pt)
        assertContentEquals(expected, actual)
        assertContentEquals(pt, IosLocalAuthCrypto.aesGcmDecrypt(key, iv, actual))
    }

    @Test
    fun encryptAndDecryptRoundTripWithPbkdf2() {
        val pin = IosLocalAuthCrypto.generatePin()
        val secret = "refresh-token-12345-тест-utf8"
        val payload = IosLocalAuthCrypto.encrypt(secret, pin)
        val decrypted = IosLocalAuthCrypto.decrypt(payload.data, payload.iv, payload.salt, pin)
        assertEquals(secret, decrypted)
    }

    @Test
    fun wrongPinFailsAuthentication() {
        val payload = IosLocalAuthCrypto.encrypt("secret-token", "ABCDEF12")
        assertFailsWith<IllegalArgumentException> {
            IosLocalAuthCrypto.decrypt(payload.data, payload.iv, payload.salt, "ZZZZZZ99")
        }
    }

    private fun hexToBytes(hex: String): ByteArray =
        ByteArray(hex.length / 2) { i ->
            hex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
}
