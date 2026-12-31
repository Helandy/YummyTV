package su.afk.yummy.tv.data.account.mapper

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import su.afk.yummy.tv.core.network.yani.YaniApiJson
import su.afk.yummy.tv.data.account.dto.passkey.YaniPasskeyChallengeDto
import su.afk.yummy.tv.data.account.dto.passkey.YaniPasskeyExcludeCredentialDto
import su.afk.yummy.tv.data.account.dto.passkey.YaniPasskeyGenDto
import su.afk.yummy.tv.data.account.dto.passkey.YaniPasskeyPubKeyCredParamDto
import su.afk.yummy.tv.data.account.dto.passkey.YaniPasskeyRpDto
import su.afk.yummy.tv.data.account.dto.passkey.YaniPasskeyUserDto
import su.afk.yummy.tv.data.account.utils.decodeBase64Flexible
import su.afk.yummy.tv.data.account.utils.encodeBase64UrlNoPad
import su.afk.yummy.tv.data.account.utils.extractPasskeyAttestationKeyData
import java.io.ByteArrayOutputStream

class YaniPasskeyMapperTest {

    @Test
    fun `toPasskeyCreationOptions normalizes base64 challenge and utf8 user id to base64url without padding`() {
        // Байты [0xFB, 0xFF, 0x01] в стандартном Base64 дают "+/8B", а в Base64URL — "-_8B"
        val dto = YaniPasskeyGenDto(
            challenge = "+/8B==",
            rp = YaniPasskeyRpDto(id = "api.yani.tv", name = "YummyAnime Auth"),
            user = YaniPasskeyUserDto(id = "id12345", name = "sandy", displayName = "Sandy"),
            pubKeyCredParams = listOf(YaniPasskeyPubKeyCredParamDto(type = "public-key", alg = -7)),
            excludeCredentials = listOf(YaniPasskeyExcludeCredentialDto(id = "+/8B==", type = "public-key")),
            timeout = 60_000L,
        )

        val options = dto.toPasskeyCreationOptions()
        val json = Json.parseToJsonElement(options.requestJson).jsonObject

        assertEquals("-_8B", json.getValue("challenge").jsonPrimitive.content)
        assertEquals("api.yani.tv", json.getValue("rp").jsonObject.getValue("id").jsonPrimitive.content)
        val encodedUserId = json.getValue("user").jsonObject.getValue("id").jsonPrimitive.content
        assertFalse(encodedUserId.contains('='))
        assertEquals("id12345", decodeBase64Flexible(encodedUserId).decodeToString())
        assertEquals(
            "-_8B",
            json.getValue("excludeCredentials").jsonArray.single().jsonObject.getValue("id").jsonPrimitive.content,
        )
        assertEquals(
            -7,
            json.getValue("pubKeyCredParams").jsonArray.single().jsonObject.getValue("alg").jsonPrimitive.int,
        )
    }

    @Test
    fun `toPasskeyLoginRequest converts standard base64 challenge to base64url and sets fallback rpId`() {
        val dto = YaniPasskeyChallengeDto(challenge = "+/8B==", id = 777L)

        val request = dto.toPasskeyLoginRequest(fallbackRpId = "api.yani.tv")
        val json = Json.parseToJsonElement(request.requestJson).jsonObject

        assertEquals(777L, request.challengeId)
        assertEquals("-_8B", json.getValue("challenge").jsonPrimitive.content)
        assertEquals("api.yani.tv", json.getValue("rpId").jsonPrimitive.content)
    }

    @Test
    fun `toYaniCreatePasskeyBodyDto preserves explicit publicKey fields from Credential Manager`() {
        val responseJson = """
            {
              "id": "Y3JlZC0x",
              "rawId": "Y3JlZC0x",
              "type": "public-key",
              "authenticatorAttachment": "platform",
              "response": {
                "clientDataJSON": "Y2xpZW50LWRhdGE",
                "attestationObject": "YXR0ZXN0YXRpb24",
                "authenticatorData": "YXV0aC1kYXRh",
                "publicKey": "cHVibGljLWtleQ",
                "publicKeyAlgorithm": -7
              }
            }
        """.trimIndent()

        val body = responseJson.toYaniCreatePasskeyBodyDto(::extractPasskeyAttestationKeyData)

        assertEquals("Y3JlZC0x", body.id)
        assertEquals("platform", body.type)
        assertEquals("cHVibGljLWtleQ", body.response.publicKey)
        assertEquals(-7, body.response.publicKeyAlgorithm)
        assertEquals("YXR0ZXN0YXRpb24", body.response.attestationObject)
        assertEquals("Y2xpZW50LWRhdGE", body.response.clientDataJson)
        assertEquals("YXV0aC1kYXRh", body.response.authenticatorData)
    }

    @Test
    fun `toYaniCreatePasskeyBodyDto extracts P256 SPKI key and authData from CBOR attestationObject`() {
        val x = ByteArray(32) { (it + 1).toByte() }
        val y = ByteArray(32) { (it + 33).toByte() }
        val attestationBase64Url = buildSampleP256AttestationObject(x = x, y = y)

        val responseJson = """
            {
              "id": "Y3JlZC1jYm9y",
              "type": "public-key",
              "authenticatorAttachment": "cross-platform",
              "response": {
                "clientDataJSON": "Y2xpZW50LWRhdGE",
                "attestationObject": "$attestationBase64Url"
              }
            }
        """.trimIndent()

        val body = responseJson.toYaniCreatePasskeyBodyDto(::extractPasskeyAttestationKeyData)

        assertEquals("Y3JlZC1jYm9y", body.id)
        assertEquals("cross-platform", body.type)
        assertEquals(-7, body.response.publicKeyAlgorithm)
        assertTrue(body.response.authenticatorData.isNotEmpty())
        val spkiBytes = decodeBase64Flexible(body.response.publicKey)
        // 27 байт DER-префикса P-256 + 32 байта X + 32 байта Y = 91 байт
        assertEquals(91, spkiBytes.size)
        assertEquals(0x04, spkiBytes[26].toInt() and 0xFF)
        assertEquals(x.toList(), spkiBytes.copyOfRange(27, 59).toList())
        assertEquals(y.toList(), spkiBytes.copyOfRange(59, 91).toList())
    }

    @Test
    fun `toYaniPasskeyAuthBodyDto serializes need_json true and handles null userHandle`() {
        val responseJson = """
            {
              "id": "Y3JlZC0y",
              "type": "public-key",
              "response": {
                "clientDataJSON": "Y2xpZW50",
                "authenticatorData": "YXV0aA",
                "signature": "c2ln",
                "userHandle": null
              }
            }
        """.trimIndent()

        val body = responseJson.toYaniPasskeyAuthBodyDto(challengeId = 555L)
        val encodedJson = YaniApiJson.encodeToString(body)

        assertEquals("Y3JlZC0y", body.id)
        assertEquals(555L, body.challengeId)
        assertEquals("", body.response.userHandle)
        assertEquals("YXV0aA", body.response.authenticatorData)
        assertEquals("Y2xpZW50", body.response.clientDataJson)
        assertEquals("c2ln", body.response.signature)
        assertTrue(encodedJson.contains(""""need_json":true"""))
    }

    /** Собирает валидный CBOR `attestationObject` (`{"fmt":"none","authData":<bytes>}`) с ключом COSE EC2 P-256 (`alg = -7`). */
    private fun buildSampleP256AttestationObject(
        x: ByteArray,
        y: ByteArray,
    ): String {
        val coseKey = ByteArrayOutputStream().apply {
            write(0xA5) // map(5)
            write(0x01)
            write(0x02) // 1 (kty): 2 (EC2)
            write(0x03)
            write(0x26) // 3 (alg): -7 (ES256 -> -1 - 6 = 0x26)
            write(0x20)
            write(0x01) // -1 (crv): 1 (P-256)
            write(0x21)
            write(0x58)
            write(32)
            write(x) // -2 (x): bytes(32)
            write(0x22)
            write(0x58)
            write(32)
            write(y) // -3 (y): bytes(32)
        }.toByteArray()

        val authData = ByteArrayOutputStream().apply {
            write(ByteArray(32)) // rpIdHash
            write(0x45) // flags: UP | UV | AT (0x40)
            write(ByteArray(4)) // signCount
            write(ByteArray(16)) // aaguid
            write(0x00)
            write(0x04) // credIdLen = 4
            write(byteArrayOf(1, 2, 3, 4)) // credId
            write(coseKey)
        }.toByteArray()

        val attestationCbor = ByteArrayOutputStream().apply {
            write(0xA2) // map(2)
            write(0x63)
            write("fmt".encodeToByteArray())
            write(0x64)
            write("none".encodeToByteArray())
            write(0x68)
            write("authData".encodeToByteArray())
            write(0x58)
            write(authData.size)
            write(authData)
        }.toByteArray()

        return encodeBase64UrlNoPad(attestationCbor)
    }
}
