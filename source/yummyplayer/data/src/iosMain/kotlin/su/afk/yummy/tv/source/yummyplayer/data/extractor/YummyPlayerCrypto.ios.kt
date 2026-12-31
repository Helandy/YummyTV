@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)

package su.afk.yummy.tv.source.yummyplayer.data.extractor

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
import platform.CoreCrypto.CC_SHA256
import platform.CoreCrypto.CC_SHA256_DIGEST_LENGTH
import platform.CoreCrypto.ccNoPadding
import platform.CoreCrypto.kCCAlgorithmAES
import platform.CoreCrypto.kCCDecrypt
import platform.CoreCrypto.kCCModeCTR
import platform.CoreCrypto.kCCModeOptionCTR_BE
import platform.CoreCrypto.kCCSuccess
import platform.posix.size_tVar

internal actual fun sha256(bytes: ByteArray): ByteArray {
    val digest = ByteArray(CC_SHA256_DIGEST_LENGTH)
    bytes.usePinned { inputPinned ->
        digest.usePinned { outputPinned ->
            CC_SHA256(
                data = if (bytes.isEmpty()) null else inputPinned.addressOf(0),
                len = bytes.size.toUInt(),
                md = outputPinned.addressOf(0).reinterpret(),
            )
        }
    }
    return digest
}

internal actual fun aes128CtrDecrypt(
    ciphertext: ByteArray,
    key: ByteArray,
    iv: ByteArray,
): ByteArray {
    if (ciphertext.isEmpty()) return ByteArray(0)
    val output = ByteArray(ciphertext.size)
    memScoped {
        val cryptorRef = alloc<CCCryptorRefVar>()
        val createStatus = key.usePinned { keyPinned ->
            iv.usePinned { ivPinned ->
                CCCryptorCreateWithMode(
                    op = kCCDecrypt,
                    mode = kCCModeCTR,
                    alg = kCCAlgorithmAES,
                    padding = ccNoPadding,
                    iv = ivPinned.addressOf(0),
                    key = keyPinned.addressOf(0),
                    keyLength = key.size.toULong(),
                    tweak = null,
                    tweakLength = 0u,
                    numRounds = 0,
                    options = kCCModeOptionCTR_BE,
                    cryptorRef = cryptorRef.ptr,
                )
            }
        }
        require(createStatus == kCCSuccess) { "CCCryptorCreateWithMode failed with status $createStatus" }
        try {
            val outMoved = alloc<size_tVar>()
            val updateStatus = ciphertext.usePinned { inPinned ->
                output.usePinned { outPinned ->
                    CCCryptorUpdate(
                        cryptorRef = cryptorRef.value,
                        dataIn = inPinned.addressOf(0),
                        dataInLength = ciphertext.size.toULong(),
                        dataOut = outPinned.addressOf(0),
                        dataOutAvailable = output.size.toULong(),
                        dataOutMoved = outMoved.ptr,
                    )
                }
            }
            require(updateStatus == kCCSuccess) { "CCCryptorUpdate failed with status $updateStatus" }
            val count = outMoved.value.toInt()
            return if (count == output.size) output else output.copyOf(count)
        } finally {
            CCCryptorRelease(cryptorRef.value)
        }
    }
}
