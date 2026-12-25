package su.afk.yummy.tv.data.account.utils

import su.afk.yummy.tv.data.account.dto.passkey.PasskeyAttestationKeyData
import java.math.BigInteger
import java.security.KeyFactory
import java.security.spec.RSAPublicKeySpec

private const val FLAG_ATTESTED_CREDENTIAL_DATA = 0x40
private const val MIN_ATTESTED_AUTH_DATA_BYTES = 55

private const val COSE_KEY_KTY = 1L
private const val COSE_KEY_ALG = 3L
private const val COSE_KEY_CRV_OR_RSA_N = -1L
private const val COSE_KEY_EC_X_OR_RSA_E = -2L
private const val COSE_KEY_EC_Y = -3L

private const val COSE_KTY_OKP = 1L
private const val COSE_KTY_EC2 = 2L
private const val COSE_KTY_RSA = 3L

private const val COSE_CRV_P256 = 1L
private const val COSE_CRV_ED25519 = 6L

/** ASN.1 DER-заголовок SubjectPublicKeyInfo для несжатой точки кривой P-256 (secp256r1): 26 байт + `0x04` = 27 байт перед X||Y. */
private val P256_SPKI_UNCOMPRESSED_PREFIX = byteArrayOf(
    0x30, 0x59, 0x30, 0x13, 0x06, 0x07, 0x2A, 0x86.toByte(), 0x48, 0xCE.toByte(), 0x3D, 0x02, 0x01,
    0x06, 0x08, 0x2A, 0x86.toByte(), 0x48, 0xCE.toByte(), 0x3D, 0x03, 0x01, 0x07, 0x03, 0x42, 0x00, 0x04,
)

/** ASN.1 DER-заголовок SubjectPublicKeyInfo для ключа Ed25519 (OID 1.3.101.112): 12 байт перед 32-байтным X. */
private val ED25519_SPKI_PREFIX = byteArrayOf(
    0x30, 0x2A, 0x30, 0x05, 0x06, 0x03, 0x2B, 0x65, 0x70, 0x03, 0x21, 0x00,
)

/**
 * Извлекает `authenticatorData`, `publicKey` (DER SubjectPublicKeyInfo) и `publicKeyAlgorithm` напрямую
 * из CBOR-контейнера `attestationObject`. Нужен как резервный путь для сторонних менеджеров паролей,
 * которые в `registrationResponseJson` отдают только `attestationObject` и `clientDataJSON`.
 */
internal fun extractPasskeyAttestationKeyData(attestationObjectBase64: String): PasskeyAttestationKeyData {
    val attestationBytes = decodeBase64Flexible(attestationObjectBase64)
    val root = CborReader(attestationBytes).readItem() as? Map<*, *>
        ?: throw IllegalArgumentException("attestationObject is not a CBOR map")
    val authData = root["authData"] as? ByteArray
        ?: throw IllegalArgumentException("attestationObject is missing authData")
    require(authData.size >= MIN_ATTESTED_AUTH_DATA_BYTES) { "authData is too short" }
    val flags = authData[32].toInt() and 0xFF
    require((flags and FLAG_ATTESTED_CREDENTIAL_DATA) != 0) { "authData does not contain attested credential data" }

    val credIdLength = ((authData[53].toInt() and 0xFF) shl 8) or (authData[54].toInt() and 0xFF)
    val coseKeyOffset = MIN_ATTESTED_AUTH_DATA_BYTES + credIdLength
    require(coseKeyOffset < authData.size) { "authData does not contain credentialPublicKey" }

    val coseKey = CborReader(authData, coseKeyOffset).readItem() as? Map<*, *>
        ?: throw IllegalArgumentException("credentialPublicKey is not a CBOR map")
    val kty = coseKey[COSE_KEY_KTY] as? Long
        ?: throw IllegalArgumentException("COSE_Key is missing kty")
    val alg = (coseKey[COSE_KEY_ALG] as? Long)?.toInt()
        ?: throw IllegalArgumentException("COSE_Key is missing alg")

    val spkiBytes = when (kty) {
        COSE_KTY_EC2 -> encodeEc2P256Spki(coseKey)
        COSE_KTY_RSA -> encodeRsaSpki(coseKey)
        COSE_KTY_OKP -> encodeOkpEd25519Spki(coseKey)
        else -> throw IllegalArgumentException("Unsupported COSE key type: $kty")
    }

    return PasskeyAttestationKeyData(
        authenticatorData = encodeBase64UrlNoPad(authData),
        publicKey = encodeBase64UrlNoPad(spkiBytes),
        publicKeyAlgorithm = alg,
    )
}

private fun encodeEc2P256Spki(coseKey: Map<*, *>): ByteArray {
    val crv = coseKey[COSE_KEY_CRV_OR_RSA_N] as? Long
    require(crv == COSE_CRV_P256) { "Unsupported EC2 curve: $crv" }
    val x = coseKey[COSE_KEY_EC_X_OR_RSA_E] as? ByteArray
        ?: throw IllegalArgumentException("EC2 COSE_Key is missing x")
    val y = coseKey[COSE_KEY_EC_Y] as? ByteArray
        ?: throw IllegalArgumentException("EC2 COSE_Key is missing y")
    require(x.size == 32 && y.size == 32) { "Invalid P-256 coordinate length" }
    return P256_SPKI_UNCOMPRESSED_PREFIX + x + y
}

private fun encodeRsaSpki(coseKey: Map<*, *>): ByteArray {
    val modulus = coseKey[COSE_KEY_CRV_OR_RSA_N] as? ByteArray
        ?: throw IllegalArgumentException("RSA COSE_Key is missing modulus n")
    val exponent = coseKey[COSE_KEY_EC_X_OR_RSA_E] as? ByteArray
        ?: throw IllegalArgumentException("RSA COSE_Key is missing exponent e")
    require(modulus.isNotEmpty() && exponent.isNotEmpty()) { "Invalid RSA key parameters" }
    val spec = RSAPublicKeySpec(BigInteger(1, modulus), BigInteger(1, exponent))
    return KeyFactory.getInstance("RSA").generatePublic(spec).encoded
}

private fun encodeOkpEd25519Spki(coseKey: Map<*, *>): ByteArray {
    val crv = coseKey[COSE_KEY_CRV_OR_RSA_N] as? Long
    require(crv == COSE_CRV_ED25519) { "Unsupported OKP curve: $crv" }
    val x = coseKey[COSE_KEY_EC_X_OR_RSA_E] as? ByteArray
        ?: throw IllegalArgumentException("OKP COSE_Key is missing x")
    require(x.size == 32) { "Invalid Ed25519 public key length" }
    return ED25519_SPKI_PREFIX + x
}

/** Минимальный декодер CBOR фиксированной длины для чтения `attestationObject` и `COSE_Key`. */
private class CborReader(
    private val data: ByteArray,
    startOffset: Int = 0,
) {
    private var offset: Int = startOffset

    fun readItem(): Any? {
        val initial = nextByte()
        val majorType = (initial ushr 5) and 0x07
        val additional = initial and 0x1F
        val argument = readArgument(additional)
        return when (majorType) {
            0 -> argument
            1 -> -1L - argument
            2 -> readBytes(argument.toSafeLength())
            3 -> readBytes(argument.toSafeLength()).decodeToString()
            4 -> List(argument.toSafeLength()) { readItem() }
            5 -> {
                val count = argument.toSafeLength()
                buildMap(count) {
                    repeat(count) {
                        val key = readItem()
                        val value = readItem()
                        put(key, value)
                    }
                }
            }

            6 -> readItem()
            7 -> when (additional) {
                20 -> false
                21 -> true
                22, 23 -> null
                else -> argument
            }

            else -> throw IllegalArgumentException("Unsupported CBOR major type: $majorType")
        }
    }

    private fun readArgument(additional: Int): Long = when {
        additional < 24 -> additional.toLong()
        additional == 24 -> nextByte().toLong()
        additional == 25 -> ((nextByte().toLong() shl 8) or nextByte().toLong())
        additional == 26 -> (
            (nextByte().toLong() shl 24) or
                (nextByte().toLong() shl 16) or
                (nextByte().toLong() shl 8) or
                nextByte().toLong()
            )

        additional == 27 -> {
            var value = 0L
            repeat(8) { value = (value shl 8) or nextByte().toLong() }
            require(value >= 0L) { "CBOR uint64 overflow" }
            value
        }

        else -> throw IllegalArgumentException("Indefinite or reserved CBOR additional info: $additional")
    }

    private fun Long.toSafeLength(): Int {
        require(this in 0..(data.size - offset).toLong() + 1024L && this <= Int.MAX_VALUE) {
            "Invalid CBOR item length: $this"
        }
        return toInt()
    }

    private fun readBytes(length: Int): ByteArray {
        require(length >= 0 && offset + length <= data.size) { "Unexpected end of CBOR input" }
        val slice = data.copyOfRange(offset, offset + length)
        offset += length
        return slice
    }

    private fun nextByte(): Int {
        require(offset < data.size) { "Unexpected end of CBOR input" }
        return data[offset++].toInt() and 0xFF
    }
}
