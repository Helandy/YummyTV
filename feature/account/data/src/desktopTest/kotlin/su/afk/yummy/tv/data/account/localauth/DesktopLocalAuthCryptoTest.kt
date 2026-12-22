package su.afk.yummy.tv.data.account.localauth

import su.afk.yummy.tv.data.account.utils.LocalAuthCrypto
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class DesktopLocalAuthCryptoTest {
    @Test
    fun payloadUsesAndroidCompatiblePbkdf2AesGcmParameters() {
        val pin = "1234ACDE5678"
        val token = "refresh-token-that-must-never-be-logged"
        val payload = LocalAuthCrypto.encrypt(token, pin)
        val decoder = Base64.getDecoder()
        val salt = decoder.decode(payload.salt)
        val keySpec = PBEKeySpec(pin.toCharArray(), salt, 200_000, 256)
        val key = SecretKeySpec(
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(keySpec).encoded,
            "AES",
        )
        keySpec.clearPassword()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, decoder.decode(payload.iv)))

        assertEquals(token, String(cipher.doFinal(decoder.decode(payload.data)), Charsets.UTF_8))
        assertNotEquals(token, payload.data)
        assertTrue(salt.size == 16)
    }
}
