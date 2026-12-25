package su.afk.yummy.tv.source.moon.data.utils

internal expect fun decryptMoonEnvelope(
    aesKey: ByteArray,
    body: ByteArray,
    ivSize: Int,
    tagBytes: Int,
): ByteArray
