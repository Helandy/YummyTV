package su.afk.yummy.tv.source.alloha.data.extractor

import java.security.MessageDigest
import java.util.TimeZone

internal actual fun allohaSha256Hex(input: String): String =
    MessageDigest.getInstance("SHA-256")
        .digest(input.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }

internal actual fun allohaDefaultTimeZoneId(): String = TimeZone.getDefault().id

internal actual fun allohaAvailableProcessors(): Int = Runtime.getRuntime().availableProcessors()
