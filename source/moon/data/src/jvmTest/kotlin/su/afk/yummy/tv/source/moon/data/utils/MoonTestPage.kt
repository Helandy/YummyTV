package su.afk.yummy.tv.source.moon.data.utils

import java.io.ByteArrayOutputStream
import java.util.zip.DeflaterOutputStream
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.io.encoding.Base64

/** Страница Moon для тестов: скрипт плеера, зашифрованный так же, как на сайте. */
internal object MoonTestPage {

    /** Обратное преобразование к [decodeMoonPayload]: байт состояния, 32 байта ключа, шифртекст. */
    fun encodePayload(plain: String): String {
        val header = ByteArray(33) { (it * 7 + 3).toByte() }
        var state = header[0].toInt() and 0xFF
        val body = plain.encodeToByteArray()
        val out = header + ByteArray(body.size)
        for (i in body.indices) {
            val key = header[1 + i % 32].toInt() and 0xFF
            val cipher = (body[i].toInt() and 0xFF) xor state xor key
            out[33 + i] = cipher.toByte()
            state = (cipher + key) and 0xFF
        }
        return Base64.Default.encode(out)
    }

    fun xorFile(
        file: String,
        key: String,
    ): String {
        val k = key.encodeToByteArray()
        val raw = file.encodeToByteArray()
        return Base64.Default.encode(ByteArray(raw.size) { (raw[it].toInt() xor k[it % k.size].toInt()).toByte() })
    }

    fun page(
        file: String,
        key: String = "s3cr3t",
    ): String {
        val script = """var k = "$key"; player({file: f("${xorFile(file, key)}")});"""
        return "<script>eval(atob(\"${encodePayload(script)}\"))</script>"
    }

    /** Внешняя AES-256-GCM + deflate обёртка страницы Moon (`<script type="application/octet-stream">`). */
    fun wrappedPage(
        file: String,
        key: String = "s3cr3t",
    ): String {
        val innerHtml = "<!DOCTYPE html><html><body>${page(file, key)}</body></html>"
        val deflated = ByteArrayOutputStream().also { out ->
            DeflaterOutputStream(out).use { it.write(innerHtml.encodeToByteArray()) }
        }.toByteArray()
        val iv = ByteArray(12) { (it + 1).toByte() }
        val share1 = ByteArray(32) { (it * 3 + 5).toByte() }
        val share2 = ByteArray(32) { (it * 11 + 7).toByte() }
        val aesKey = ByteArray(32) { i -> (share1[i].toInt() xor share2[i].toInt()).toByte() }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(aesKey, "AES"), GCMParameterSpec(128, iv))
        val body = iv + cipher.doFinal(deflated)
        val splitAt = 16
        val raw = body.copyOfRange(0, splitAt) + share1 + body.copyOfRange(splitAt, body.size)
        return """<!DOCTYPE html><html><body><script type="application/octet-stream" id="_test">${Base64.Default.encode(
            raw,
        )}</script>""" +
            """<script>(function(){var a=b.slice($splitAt,${splitAt + 32}),c=atob('${Base64.Default.encode(
                share2,
            )}');})();</script></body></html>"""
    }
}
