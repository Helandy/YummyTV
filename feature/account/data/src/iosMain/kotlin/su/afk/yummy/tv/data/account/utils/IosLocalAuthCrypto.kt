@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package su.afk.yummy.tv.data.account.utils

import kotlinx.cinterop.UByteVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import platform.CoreCrypto.CCCrypt
import platform.CoreCrypto.CCKeyDerivationPBKDF
import platform.CoreCrypto.kCCAlgorithmAES
import platform.CoreCrypto.kCCEncrypt
import platform.CoreCrypto.kCCOptionECBMode
import platform.CoreCrypto.kCCPBKDF2
import platform.CoreCrypto.kCCPRFHmacAlgSHA256
import platform.CoreCrypto.kCCSuccess
import platform.Security.SecRandomCopyBytes
import platform.Security.errSecSuccess
import platform.Security.kSecRandomDefault
import platform.posix.size_tVar
import su.afk.yummy.tv.domain.account.model.LocalAuthCode
import kotlin.io.encoding.Base64

/**
 * Криптография локальной передачи сессии на iOS, байт-в-байт совместимая с JVM `LocalAuthCrypto`:
 * PBKDF2-HMAC-SHA256 (200 000 итераций, 16-байтная соль, 256-битный ключ) + AES-256-GCM
 * (12-байтный IV, 128-битный тег аутентификации, NIST SP 800-38D).
 */
internal object IosLocalAuthCrypto {
    private const val KEY_BYTES = 32
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val TAG_BYTES = 16
    private const val BLOCK_BYTES = 16
    private const val ITERATIONS = 200_000u

    data class EncryptedPayload(
        val data: String,
        val iv: String,
        val salt: String,
    )

    fun generatePin(): String {
        val alphabet = LocalAuthCode.ALPHABET
        val randomBytes = secureRandomBytes(LocalAuthCode.LENGTH)
        val chars = CharArray(LocalAuthCode.LENGTH) { i ->
            alphabet[(randomBytes[i].toInt() and 0xFF) % alphabet.length]
        }
        return chars.concatToString()
    }

    fun encrypt(
        data: String,
        pin: String,
    ): EncryptedPayload {
        val salt = secureRandomBytes(SALT_BYTES)
        val iv = secureRandomBytes(IV_BYTES)
        val key = deriveKey(pin, salt)
        try {
            val encrypted = aesGcmEncrypt(key = key, iv = iv, plaintext = data.encodeToByteArray())
            return EncryptedPayload(
                data = Base64.encode(encrypted),
                iv = Base64.encode(iv),
                salt = Base64.encode(salt),
            )
        } finally {
            key.fill(0)
        }
    }

    fun decrypt(
        encryptedData: String,
        ivBase64: String,
        saltBase64: String,
        pin: String,
    ): String {
        val cipherWithTag = Base64.decode(encryptedData)
        val iv = Base64.decode(ivBase64)
        val salt = Base64.decode(saltBase64)
        val key = deriveKey(pin, salt)
        try {
            val plaintext = aesGcmDecrypt(key = key, iv = iv, ciphertextWithTag = cipherWithTag)
            return plaintext.decodeToString()
        } finally {
            key.fill(0)
        }
    }

    internal fun aesGcmEncrypt(
        key: ByteArray,
        iv: ByteArray,
        plaintext: ByteArray,
    ): ByteArray {
        require(key.size == KEY_BYTES) { "AES-256 requires 32-byte key" }
        require(iv.size == IV_BYTES) { "GCM requires 12-byte IV" }
        val h = aesEcbEncryptBlock(key, ByteArray(BLOCK_BYTES))
        val j0 = ByteArray(BLOCK_BYTES)
        iv.copyInto(j0, 0, 0, IV_BYTES)
        j0[15] = 1

        val counter = j0.copyOf()
        inc32(counter)
        val ciphertext = gctr(key, counter, plaintext)
        val s = ghash(h, ciphertext)
        val tag = gctr(key, j0, s)

        val output = ByteArray(ciphertext.size + TAG_BYTES)
        ciphertext.copyInto(output, 0)
        tag.copyInto(output, ciphertext.size)
        return output
    }

    internal fun aesGcmDecrypt(
        key: ByteArray,
        iv: ByteArray,
        ciphertextWithTag: ByteArray,
    ): ByteArray {
        require(key.size == KEY_BYTES) { "AES-256 requires 32-byte key" }
        require(iv.size == IV_BYTES) { "GCM requires 12-byte IV" }
        require(ciphertextWithTag.size >= TAG_BYTES) { "Ciphertext shorter than GCM tag" }

        val cipherLen = ciphertextWithTag.size - TAG_BYTES
        val ciphertext = ciphertextWithTag.copyOfRange(0, cipherLen)
        val receivedTag = ciphertextWithTag.copyOfRange(cipherLen, ciphertextWithTag.size)

        val h = aesEcbEncryptBlock(key, ByteArray(BLOCK_BYTES))
        val j0 = ByteArray(BLOCK_BYTES)
        iv.copyInto(j0, 0, 0, IV_BYTES)
        j0[15] = 1

        val s = ghash(h, ciphertext)
        val expectedTag = gctr(key, j0, s)
        if (!constantTimeEquals(expectedTag, receivedTag)) {
            throw IllegalArgumentException("AES-GCM authentication tag mismatch")
        }

        val counter = j0.copyOf()
        inc32(counter)
        return gctr(key, counter, ciphertext)
    }

    private fun deriveKey(
        pin: String,
        salt: ByteArray,
    ): ByteArray {
        val pinBytes = pin.encodeToByteArray()
        val derived = ByteArray(KEY_BYTES)
        val status = pinBytes.usePinned { pinPinned ->
            salt.usePinned { saltPinned ->
                derived.usePinned { outPinned ->
                    CCKeyDerivationPBKDF(
                        algorithm = kCCPBKDF2,
                        password = pinPinned.addressOf(0),
                        passwordLen = pinBytes.size.toULong(),
                        salt = saltPinned.addressOf(0).reinterpret<UByteVar>(),
                        saltLen = salt.size.toULong(),
                        prf = kCCPRFHmacAlgSHA256,
                        rounds = ITERATIONS,
                        derivedKey = outPinned.addressOf(0).reinterpret<UByteVar>(),
                        derivedKeyLen = KEY_BYTES.toULong(),
                    )
                }
            }
        }
        check(status == kCCSuccess) { "PBKDF2 key derivation failed: $status" }
        return derived
    }

    private fun gctr(
        key: ByteArray,
        initialCounter: ByteArray,
        input: ByteArray,
    ): ByteArray {
        if (input.isEmpty()) return ByteArray(0)
        val output = ByteArray(input.size)
        val cb = initialCounter.copyOf()
        var offset = 0
        while (offset < input.size) {
            val mask = aesEcbEncryptBlock(key, cb)
            val chunk = minOf(BLOCK_BYTES, input.size - offset)
            for (i in 0 until chunk) {
                output[offset + i] = (input[offset + i].toInt() xor mask[i].toInt()).toByte()
            }
            offset += chunk
            inc32(cb)
        }
        return output
    }

    private fun ghash(
        h: ByteArray,
        ciphertext: ByteArray,
    ): ByteArray {
        val y = ByteArray(BLOCK_BYTES)
        var offset = 0
        while (offset < ciphertext.size) {
            val chunk = minOf(BLOCK_BYTES, ciphertext.size - offset)
            for (i in 0 until chunk) {
                y[i] = (y[i].toInt() xor ciphertext[offset + i].toInt()).toByte()
            }
            gf128MulInPlace(y, h)
            offset += chunk
        }
        // Length block: 64-bit AAD bit length (0) || 64-bit ciphertext bit length
        val lenBits = ciphertext.size.toLong() * 8L
        for (i in 0 until 8) {
            val shift = (7 - i) * 8
            y[8 + i] = (y[8 + i].toInt() xor ((lenBits ushr shift) and 0xFFL).toInt()).toByte()
        }
        gf128MulInPlace(y, h)
        return y
    }

    private fun gf128MulInPlace(
        x: ByteArray,
        y: ByteArray,
    ) {
        var zHi = 0L
        var zLo = 0L
        var vHi = readLongBE(y, 0)
        var vLo = readLongBE(y, 8)
        for (byteIdx in 0 until BLOCK_BYTES) {
            val b = x[byteIdx].toInt() and 0xFF
            for (bit in 7 downTo 0) {
                if (((b ushr bit) and 1) != 0) {
                    zHi = zHi xor vHi
                    zLo = zLo xor vLo
                }
                val lsb = vLo and 1L
                vLo = (vLo ushr 1) or (vHi shl 63)
                vHi = vHi ushr 1
                if (lsb != 0L) {
                    vHi = vHi xor (0xE1L shl 56)
                }
            }
        }
        writeLongBE(x, 0, zHi)
        writeLongBE(x, 8, zLo)
    }

    private fun inc32(counter: ByteArray) {
        for (i in 15 downTo 12) {
            val next = (counter[i].toInt() and 0xFF) + 1
            counter[i] = (next and 0xFF).toByte()
            if (next <= 0xFF) break
        }
    }

    private fun aesEcbEncryptBlock(
        key: ByteArray,
        block: ByteArray,
    ): ByteArray = memScoped {
        val output = ByteArray(BLOCK_BYTES)
        val outMoved = alloc<size_tVar>()
        val status = key.usePinned { keyPinned ->
            block.usePinned { inPinned ->
                output.usePinned { outPinned ->
                    CCCrypt(
                        op = kCCEncrypt,
                        alg = kCCAlgorithmAES,
                        options = kCCOptionECBMode,
                        key = keyPinned.addressOf(0),
                        keyLength = key.size.toULong(),
                        iv = null,
                        dataIn = inPinned.addressOf(0),
                        dataInLength = BLOCK_BYTES.toULong(),
                        dataOut = outPinned.addressOf(0),
                        dataOutAvailable = BLOCK_BYTES.toULong(),
                        dataOutMoved = outMoved.ptr,
                    )
                }
            }
        }
        check(status == kCCSuccess && outMoved.value.toInt() == BLOCK_BYTES) {
            "AES-ECB block encrypt failed: $status"
        }
        output
    }

    private fun secureRandomBytes(size: Int): ByteArray {
        val out = ByteArray(size)
        val status = out.usePinned { pinned ->
            SecRandomCopyBytes(kSecRandomDefault, size.toULong(), pinned.addressOf(0))
        }
        check(status == errSecSuccess) { "SecRandomCopyBytes failed: $status" }
        return out
    }

    private fun constantTimeEquals(
        a: ByteArray,
        b: ByteArray,
    ): Boolean {
        if (a.size != b.size) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].toInt() xor b[i].toInt())
        }
        return diff == 0
    }

    private fun readLongBE(
        bytes: ByteArray,
        offset: Int,
    ): Long {
        var v = 0L
        for (i in 0 until 8) {
            v = (v shl 8) or (bytes[offset + i].toLong() and 0xFFL)
        }
        return v
    }

    private fun writeLongBE(
        bytes: ByteArray,
        offset: Int,
        value: Long,
    ) {
        for (i in 0 until 8) {
            bytes[offset + i] = ((value ushr ((7 - i) * 8)) and 0xFFL).toByte()
        }
    }
}
