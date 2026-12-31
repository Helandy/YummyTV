// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)
package su.afk.yummy.tv.source.yummyplayer.data.extractor

import kotlin.io.encoding.Base64

internal expect fun sha256(bytes: ByteArray): ByteArray

internal expect fun aes128CtrDecrypt(
    ciphertext: ByteArray,
    key: ByteArray,
    iv: ByteArray,
): ByteArray

internal object YummyPlayerCrypto {

    private const val BMP_HEADER_SIZE = 54
    private const val BMP_MAGIC_B: Byte = 0x42 // 'B'
    private const val BMP_MAGIC_M: Byte = 0x4D // 'M'
    private const val KEY_RAW_LENGTH = 32
    private const val AES_KEY_LENGTH = 16
    private const val IV_LENGTH = 16
    private val KEY_DERIVATION_SALT = "yp-k1".encodeToByteArray()

    private val BMP_REWRITE_PATTERN = Regex("""(?i)(?:^|/)enc/.+\.m4s$|(?:^|/)manifest/[^/]+/manifest\.mpd$""")

    /**
     * Выводит 16-байтный ключ AES-128-CTR из base64-поля `k` (32 байта):
     * `digest = SHA-256(k[0..15] || "yp-k1")`, `key = k[16..31] XOR digest[0..15]`.
     */
    fun deriveAesKey(base64Key: String): ByteArray {
        val raw = Base64.Default.decode(base64Key.trim())
        require(raw.size == KEY_RAW_LENGTH) {
            "Expected 32-byte key material, got ${raw.size}"
        }
        val input = ByteArray(AES_KEY_LENGTH + KEY_DERIVATION_SALT.size)
        raw.copyInto(input, destinationOffset = 0, startIndex = 0, endIndex = AES_KEY_LENGTH)
        KEY_DERIVATION_SALT.copyInto(input, destinationOffset = AES_KEY_LENGTH)
        val digest = sha256(input)
        return ByteArray(AES_KEY_LENGTH) { i ->
            (raw[AES_KEY_LENGTH + i].toInt() xor digest[i].toInt()).toByte()
        }
    }

    /**
     * Снимает 54-байтный BMP-заголовок, если буфер начинается с сигнатуры `BM` (`0x42 0x4D`).
     * Если заголовка нет — возвращает буфер без изменений.
     */
    fun stripBmpHeader(bytes: ByteArray): ByteArray {
        if (bytes.size >= BMP_HEADER_SIZE &&
            bytes[0] == BMP_MAGIC_B &&
            bytes[1] == BMP_MAGIC_M
        ) {
            return bytes.copyOfRange(BMP_HEADER_SIZE, bytes.size)
        }
        return bytes
    }

    /**
     * Расшифровывает сегмент AES-128-CTR: первые 16 байт — counter/IV, остальные — шифротекст.
     */
    fun decryptSegment(
        bytes: ByteArray,
        aesKey: ByteArray,
    ): ByteArray {
        require(bytes.size > IV_LENGTH) {
            "Encrypted segment too short: ${bytes.size} bytes"
        }
        require(aesKey.size == AES_KEY_LENGTH) {
            "Expected 16-byte AES key, got ${aesKey.size}"
        }
        val iv = bytes.copyOfRange(0, IV_LENGTH)
        val ciphertext = bytes.copyOfRange(IV_LENGTH, bytes.size)
        return aes128CtrDecrypt(ciphertext = ciphertext, key = aesKey, iv = iv)
    }

    fun shouldRewriteToBmp(path: String): Boolean = BMP_REWRITE_PATTERN.containsMatchIn(path)

    fun toBmpPath(path: String): String = when {
        path.endsWith(".m4s", ignoreCase = true) -> path.dropLast(4) + ".bmp"
        path.endsWith(".mpd", ignoreCase = true) -> path.dropLast(4) + ".bmp"
        else -> path
    }

    fun isEncryptedPath(path: String): Boolean =
        path.contains("/enc/", ignoreCase = true) || path.startsWith("enc/", ignoreCase = true)
}
