package su.afk.yummy.tv.source.moon.data.utils

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import platform.CoreCrypto.CCCryptorCreateWithMode
import platform.CoreCrypto.CCCryptorRefVar
import platform.CoreCrypto.CCCryptorRelease
import platform.CoreCrypto.CCCryptorUpdate
import platform.CoreCrypto.ccNoPadding
import platform.CoreCrypto.kCCAlgorithmAES
import platform.CoreCrypto.kCCDecrypt
import platform.CoreCrypto.kCCModeCTR
import platform.CoreCrypto.kCCModeOptionCTR_BE
import platform.CoreCrypto.kCCSuccess
import platform.posix.size_tVar
import platform.zlib.Z_NO_FLUSH
import platform.zlib.Z_OK
import platform.zlib.Z_STREAM_END
import platform.zlib.inflate
import platform.zlib.inflateEnd
import platform.zlib.inflateInit
import platform.zlib.z_stream

@OptIn(ExperimentalForeignApi::class)
internal actual fun decryptMoonEnvelope(
    aesKey: ByteArray,
    body: ByteArray,
    ivSize: Int,
    tagBytes: Int,
): ByteArray {
    val ciphertextLen = body.size - ivSize - tagBytes
    require(ciphertextLen > 0) { "Invalid Moon AES-GCM body size" }
    // AES-GCM payload encryption uses AES-CTR starting at J0 + 1 = iv(12) || 0x00000002.
    val counterIv = ByteArray(16)
    body.copyInto(counterIv, destinationOffset = 0, startIndex = 0, endIndex = ivSize)
    counterIv[15] = 2

    val ciphertext = body.copyOfRange(ivSize, ivSize + ciphertextLen)
    val deflated = aesCtrDecrypt(aesKey, counterIv, ciphertext)
    return zlibInflate(deflated)
}

@OptIn(ExperimentalForeignApi::class)
private fun aesCtrDecrypt(
    key: ByteArray,
    counterIv: ByteArray,
    input: ByteArray,
): ByteArray = memScoped {
    val cryptorRef = alloc<CCCryptorRefVar>()
    val createStatus = key.usePinned { keyPinned ->
        counterIv.usePinned { ivPinned ->
            CCCryptorCreateWithMode(
                op = kCCDecrypt,
                mode = kCCModeCTR,
                alg = kCCAlgorithmAES,
                padding = ccNoPadding.toUInt(),
                iv = ivPinned.addressOf(0),
                key = keyPinned.addressOf(0),
                keyLength = key.size.toULong(),
                tweak = null,
                tweakLength = 0uL,
                numRounds = 0,
                options = kCCModeOptionCTR_BE,
                cryptorRef = cryptorRef.ptr,
            )
        }
    }
    check(createStatus == kCCSuccess) { "CCCryptorCreateWithMode failed: $createStatus" }
    val cryptor = cryptorRef.value ?: error("Null CCCryptorRef")
    try {
        val output = ByteArray(input.size)
        val outMoved = alloc<size_tVar>()
        val updateStatus = input.usePinned { inPinned ->
            output.usePinned { outPinned ->
                CCCryptorUpdate(
                    cryptorRef = cryptor,
                    dataIn = inPinned.addressOf(0),
                    dataInLength = input.size.toULong(),
                    dataOut = outPinned.addressOf(0),
                    dataOutAvailable = output.size.toULong(),
                    dataOutMoved = outMoved.ptr,
                )
            }
        }
        check(updateStatus == kCCSuccess) { "CCCryptorUpdate failed: $updateStatus" }
        output.copyOf(outMoved.value.toInt())
    } finally {
        CCCryptorRelease(cryptor)
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun zlibInflate(input: ByteArray): ByteArray = memScoped {
    val stream = alloc<z_stream>()
    check(inflateInit(stream.ptr) == Z_OK) { "zlib inflateInit failed" }
    val chunks = ArrayList<ByteArray>()
    var total = 0
    try {
        input.usePinned { inPinned ->
            stream.next_in = inPinned.addressOf(0).reinterpret()
            stream.avail_in = input.size.toUInt()
            val buf = ByteArray(16 * 1024)
            buf.usePinned { outPinned ->
                var finished = false
                while (!finished) {
                    stream.next_out = outPinned.addressOf(0).reinterpret()
                    stream.avail_out = buf.size.toUInt()
                    val status = inflate(stream.ptr, Z_NO_FLUSH)
                    val produced = buf.size - stream.avail_out.toInt()
                    if (produced > 0) {
                        chunks.add(buf.copyOf(produced))
                        total += produced
                    }
                    when (status) {
                        Z_STREAM_END -> finished = true
                        Z_OK -> finished = produced == 0 && stream.avail_in == 0u
                        else -> error("zlib inflate failed: $status")
                    }
                }
            }
        }
    } finally {
        inflateEnd(stream.ptr)
    }
    val result = ByteArray(total)
    var offset = 0
    for (chunk in chunks) {
        chunk.copyInto(result, destinationOffset = offset)
        offset += chunk.size
    }
    result
}
