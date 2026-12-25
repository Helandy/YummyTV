package su.afk.yummy.tv.source.moon.data.utils

import java.io.ByteArrayInputStream
import java.util.zip.InflaterInputStream
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

internal actual fun decryptMoonEnvelope(
    aesKey: ByteArray,
    body: ByteArray,
    ivSize: Int,
    tagBytes: Int,
): ByteArray {
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(aesKey, "AES"), GCMParameterSpec(tagBytes * 8, body, 0, ivSize))
    val deflated = cipher.doFinal(body, ivSize, body.size - ivSize)
    return InflaterInputStream(ByteArrayInputStream(deflated)).use { it.readBytes() }
}
