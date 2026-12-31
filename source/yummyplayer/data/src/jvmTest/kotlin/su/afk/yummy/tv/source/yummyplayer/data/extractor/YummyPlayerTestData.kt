package su.afk.yummy.tv.source.yummyplayer.data.extractor

import su.afk.yummy.tv.feature.player.extractor.network.PlayerHttpResponse
import java.net.HttpURLConnection
import java.net.URL
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

internal object YummyPlayerTestData {

    fun sampleKeyPair(seed: Int = 7): Pair<String, ByteArray> {
        val raw = ByteArray(32) { i -> (i + seed).toByte() }
        val base64 = Base64.getEncoder().encodeToString(raw)
        return base64 to YummyPlayerCrypto.deriveAesKey(base64)
    }

    fun wrapBmp(payload: ByteArray): ByteArray {
        val header = ByteArray(54) { 0 }.apply {
            this[0] = 'B'.code.toByte()
            this[1] = 'M'.code.toByte()
        }
        return header + payload
    }

    fun encryptSegment(
        plaintext: ByteArray,
        aesKey: ByteArray,
        ivSeed: Int = 0x20,
    ): ByteArray {
        val iv = ByteArray(16) { i -> (ivSeed + i).toByte() }
        val cipher = Cipher.getInstance("AES/CTR/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(aesKey, "AES"), IvParameterSpec(iv))
        return iv + cipher.doFinal(plaintext)
    }

    fun binaryResponse(
        bytes: ByteArray,
        statusCode: Int = 200,
    ): PlayerHttpResponse =
        PlayerHttpResponse(statusCode = statusCode, body = "", headers = emptyMap(), bodyBytes = bytes)

    data class LocalHttpResult(
        val code: Int,
        val body: ByteArray,
        val headers: Map<String, List<String>>,
    )

    fun localRequest(
        url: String,
        method: String = "GET",
        headers: Map<String, String> = emptyMap(),
    ): LocalHttpResult {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = method
        conn.connectTimeout = 3_000
        conn.readTimeout = 3_000
        headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
        val code = conn.responseCode
        val stream = if (code in 200..399) conn.inputStream else conn.errorStream
        val body = stream?.use { it.readBytes() } ?: byteArrayOf()
        val respHeaders = conn.headerFields.filterKeys { it != null }
        conn.disconnect()
        return LocalHttpResult(code, body, respHeaders)
    }

    val SAMPLE_MPD = """
        <?xml version="1.0" encoding="utf-8"?>
        <MPD type="static">
        <BaseURL>../../</BaseURL>
        <Period id="0">
        <AdaptationSet id="0" contentType="video">
          <Representation id="v480" mimeType="video/mp4" height="480"><SegmentTemplate initialization="enc/video/v480/init.m4s"/></Representation>
          <Representation id="v720" mimeType="video/mp4" height="720"><SegmentTemplate initialization="enc/video/v720/init.m4s"/></Representation>
          <Representation id="v1080" mimeType="video/mp4" height="1080"><SegmentTemplate initialization="enc/video/v1080/init.m4s"/></Representation>
        </AdaptationSet>
        <AdaptationSet id="1" contentType="audio" lang="ja">
          <Role schemeIdUri="urn:yummy:alias" value="alias:original"/>
          <Role schemeIdUri="urn:mpeg:dash:role:2011" value="main"/>
          <Representation id="a1" mimeType="audio/mp4"/>
        </AdaptationSet>
        <AdaptationSet id="2" contentType="audio" lang="ru">
          <Role schemeIdUri="urn:yummy:alias" value="alias:a175"/>
          <Label>Ancord</Label>
          <Representation id="a2" mimeType="audio/mp4"/>
        </AdaptationSet>
        <AdaptationSet id="3" contentType="audio" lang="ru">
          <Role schemeIdUri="urn:yummy:alias" value="alias:8ca4"/>
          <Label>AniLibria</Label>
          <Representation id="a3" mimeType="audio/mp4"/>
        </AdaptationSet>
        <AdaptationSet id="10" contentType="text" mimeType="application/x-ass" lang="en">
          <Representation id="s1"><BaseURL>subtitles/dialogue.ass</BaseURL></Representation>
        </AdaptationSet>
        </Period>
        </MPD>
    """.trimIndent()
}
