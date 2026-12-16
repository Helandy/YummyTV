package su.afk.yummy.tv.data.account.mapper

import su.afk.yummy.tv.data.account.dto.passkey.PasskeyAttestationKeyData
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import su.afk.yummy.tv.core.network.yani.YaniApiJson
import su.afk.yummy.tv.data.account.dto.passkey.WebAuthnAuthenticationResponseDto
import su.afk.yummy.tv.data.account.dto.passkey.WebAuthnRegistrationResponseDto
import su.afk.yummy.tv.data.account.dto.passkey.YaniCreatePasskeyBodyDto
import su.afk.yummy.tv.data.account.dto.passkey.YaniCreatePasskeyResponsePayloadDto
import su.afk.yummy.tv.data.account.dto.passkey.YaniPasskeyAuthAssertionDto
import su.afk.yummy.tv.data.account.dto.passkey.YaniPasskeyAuthBodyDto
import su.afk.yummy.tv.data.account.dto.passkey.YaniPasskeyChallengeDto
import su.afk.yummy.tv.data.account.dto.passkey.YaniPasskeyGenDto
import su.afk.yummy.tv.data.account.dto.passkey.YaniPasskeyPubKeyCredParamDto
import su.afk.yummy.tv.data.account.utils.encodeUtf8ToBase64UrlNoPad
import su.afk.yummy.tv.data.account.utils.normalizeToBase64UrlNoPad
import su.afk.yummy.tv.domain.account.model.PasskeyCreationOptions
import su.afk.yummy.tv.domain.account.model.PasskeyLoginRequest

private const val DEFAULT_PASSKEY_TIMEOUT_MS = 180_000L
private const val ATTACHMENT_PLATFORM = "platform"
private const val ATTACHMENT_CROSS_PLATFORM = "cross-platform"
private const val CRED_TYPE_PUBLIC_KEY = "public-key"
private const val COSE_ALG_ES256 = -7
private const val COSE_ALG_RS256 = -257

/**
 * Преобразует серверные параметры `GET /profile/passkeys/gen` в JSON-запрос
 * `PublicKeyCredentialCreationOptions` для Android Credential Manager.
 */
internal fun YaniPasskeyGenDto.toPasskeyCreationOptions(): PasskeyCreationOptions {
    require(challenge.isNotBlank()) { "Passkey creation challenge is empty" }
    require(rp.id.isNotBlank()) { "Passkey relying party id is empty" }
    require(user.id.isNotBlank()) { "Passkey user id is empty" }

    val credParams = pubKeyCredParams.ifEmpty {
        listOf(
            YaniPasskeyPubKeyCredParamDto(type = CRED_TYPE_PUBLIC_KEY, alg = COSE_ALG_ES256),
            YaniPasskeyPubKeyCredParamDto(type = CRED_TYPE_PUBLIC_KEY, alg = COSE_ALG_RS256),
        )
    }
    val resolvedTimeout = timeout?.takeIf { it > 0L } ?: DEFAULT_PASSKEY_TIMEOUT_MS

    val jsonObject = buildJsonObject {
        put("challenge", normalizeToBase64UrlNoPad(challenge))
        putJsonObject("rp") {
            put("id", rp.id)
            put("name", rp.name.ifBlank { rp.id })
        }
        putJsonObject("user") {
            // Веб-клиент Yani кодирует строковый user.id через TextEncoder().encode(user.id).
            put("id", encodeUtf8ToBase64UrlNoPad(user.id))
            put("name", user.name.ifBlank { user.id })
            put("displayName", user.displayName.ifBlank { user.name.ifBlank { user.id } })
        }
        putJsonArray("pubKeyCredParams") {
            credParams.forEach { param ->
                addJsonObject {
                    put("type", param.type.ifBlank { CRED_TYPE_PUBLIC_KEY })
                    put("alg", param.alg)
                }
            }
        }
        put("timeout", resolvedTimeout)
        put("attestation", "none")
        putJsonArray("excludeCredentials") {
            excludeCredentials
                .filter { it.id.isNotBlank() }
                .forEach { excluded ->
                    addJsonObject {
                        put("id", normalizeToBase64UrlNoPad(excluded.id))
                        put("type", excluded.type.ifBlank { CRED_TYPE_PUBLIC_KEY })
                    }
                }
        }
        putJsonObject("authenticatorSelection") {
            put("authenticatorAttachment", ATTACHMENT_PLATFORM)
            put("residentKey", "preferred")
            put("requireResidentKey", false)
            put("userVerification", "preferred")
        }
        putJsonObject("extensions") {
            put("credProps", extensions?.credProps ?: true)
        }
    }

    return PasskeyCreationOptions(requestJson = jsonObject.toString())
}

/**
 * Преобразует серверный вызов `GET /profile/passkeys/challenge` в JSON-запрос
 * `PublicKeyCredentialRequestOptions` для Android Credential Manager.
 */
internal fun YaniPasskeyChallengeDto.toPasskeyLoginRequest(fallbackRpId: String): PasskeyLoginRequest {
    require(challenge.isNotBlank()) { "Passkey login challenge is empty" }
    val resolvedRpId = rpId?.takeIf { it.isNotBlank() } ?: fallbackRpId
    require(resolvedRpId.isNotBlank()) { "Passkey login rpId is empty" }

    val jsonObject = buildJsonObject {
        put("challenge", normalizeToBase64UrlNoPad(challenge))
        put("rpId", resolvedRpId)
        put("timeout", DEFAULT_PASSKEY_TIMEOUT_MS)
        put("userVerification", "preferred")
    }

    return PasskeyLoginRequest(
        challengeId = id,
        requestJson = jsonObject.toString(),
    )
}

/**
 * Разбирает `registrationResponseJson` от Android Credential Manager в тело `POST /profile/passkeys`.
 * Если менеджер ключей не заполнил `publicKey`, `publicKeyAlgorithm` или `authenticatorData`,
 * восстанавливает их напрямую из CBOR-контейнера `attestationObject`.
 */
internal fun String.toYaniCreatePasskeyBodyDto(
    extractPasskeyAttestationKeyData: (String) -> PasskeyAttestationKeyData,
): YaniCreatePasskeyBodyDto {
    val parsed = YaniApiJson.decodeFromString<WebAuthnRegistrationResponseDto>(this)
    val credentialId = parsed.id.ifBlank { parsed.rawId }
    require(credentialId.isNotBlank()) { "Passkey registration id is empty" }
    require(parsed.response.attestationObject.isNotBlank()) { "Passkey attestationObject is empty" }
    require(parsed.response.clientDataJson.isNotBlank()) { "Passkey clientDataJSON is empty" }

    val extracted = if (
        parsed.response.publicKey.isNullOrBlank() ||
        parsed.response.publicKeyAlgorithm == null ||
        parsed.response.authenticatorData.isNullOrBlank()
    ) {
        extractPasskeyAttestationKeyData(parsed.response.attestationObject)
    } else {
        null
    }

    val publicKey = parsed.response.publicKey
        ?.takeIf { it.isNotBlank() }
        ?.let(::normalizeToBase64UrlNoPad)
        ?: extracted?.publicKey
        ?: throw IllegalArgumentException("Passkey public key is missing")

    val publicKeyAlgorithm = parsed.response.publicKeyAlgorithm
        ?: extracted?.publicKeyAlgorithm
        ?: throw IllegalArgumentException("Passkey public key algorithm is missing")

    val authenticatorData = parsed.response.authenticatorData
        ?.takeIf { it.isNotBlank() }
        ?.let(::normalizeToBase64UrlNoPad)
        ?: extracted?.authenticatorData
            .orEmpty()

    val passkeyType = if (parsed.authenticatorAttachment == ATTACHMENT_CROSS_PLATFORM) {
        ATTACHMENT_CROSS_PLATFORM
    } else {
        ATTACHMENT_PLATFORM
    }

    return YaniCreatePasskeyBodyDto(
        id = normalizeToBase64UrlNoPad(credentialId),
        type = passkeyType,
        response = YaniCreatePasskeyResponsePayloadDto(
            publicKey = publicKey,
            publicKeyAlgorithm = publicKeyAlgorithm,
            attestationObject = normalizeToBase64UrlNoPad(parsed.response.attestationObject),
            clientDataJson = normalizeToBase64UrlNoPad(parsed.response.clientDataJson),
            authenticatorData = authenticatorData,
        ),
    )
}

/**
 * Разбирает `authenticationResponseJson` от Android Credential Manager в тело `POST /profile/passkeys/auth`.
 */
internal fun String.toYaniPasskeyAuthBodyDto(challengeId: Long): YaniPasskeyAuthBodyDto {
    val parsed = YaniApiJson.decodeFromString<WebAuthnAuthenticationResponseDto>(this)
    val credentialId = parsed.id.ifBlank { parsed.rawId }
    require(credentialId.isNotBlank()) { "Passkey authentication id is empty" }
    require(parsed.response.authenticatorData.isNotBlank()) { "Passkey authenticatorData is empty" }
    require(parsed.response.clientDataJson.isNotBlank()) { "Passkey clientDataJSON is empty" }
    require(parsed.response.signature.isNotBlank()) { "Passkey signature is empty" }

    val normalizedUserHandle = parsed.response.userHandle
        ?.takeIf { it.isNotBlank() }
        ?.let(::normalizeToBase64UrlNoPad)
        .orEmpty()

    return YaniPasskeyAuthBodyDto(
        id = normalizeToBase64UrlNoPad(credentialId),
        challengeId = challengeId,
        response = YaniPasskeyAuthAssertionDto(
            userHandle = normalizedUserHandle,
            authenticatorData = normalizeToBase64UrlNoPad(parsed.response.authenticatorData),
            clientDataJson = normalizeToBase64UrlNoPad(parsed.response.clientDataJson),
            signature = normalizeToBase64UrlNoPad(parsed.response.signature),
        ),
        needJson = true,
    )
}
