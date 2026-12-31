package su.afk.yummy.tv.core.preferences.auth

import com.sun.jna.platform.win32.Crypt32Util
import com.sun.jna.platform.win32.WinCrypt
import su.afk.yummy.tv.core.preferences.api.TokenStorageMode
import java.io.File
import java.util.Base64

/** DPAPI binds secrets to the current Windows account. Never falls back to plaintext on failure. */
internal interface SecretProtector {
    fun protect(value: ByteArray): ByteArray
    fun unprotect(value: ByteArray): ByteArray
}

private object WindowsDpapiProtector : SecretProtector {
    override fun protect(value: ByteArray): ByteArray =
        Crypt32Util.cryptProtectData(value, WinCrypt.CRYPTPROTECT_UI_FORBIDDEN)

    override fun unprotect(value: ByteArray): ByteArray =
        Crypt32Util.cryptUnprotectData(value, WinCrypt.CRYPTPROTECT_UI_FORBIDDEN)
}

internal class WindowsDpapiSecretStore(
    file: File = FileDesktopSecretStore.defaultDesktopSecretsFile(),
    private val protector: SecretProtector = WindowsDpapiProtector,
) : DesktopSecretStore {
    private val delegate = FileDesktopSecretStore(file)
    override val storageMode = TokenStorageMode.KEYSTORE

    init {
        // Rewrite every legacy value in one atomic file replacement. If DPAPI fails, the
        // old file remains untouched and the exception is surfaced instead of losing tokens.
        delegate.migrateToDpapi { value ->
            val encrypted = encrypt(value)
            check(decrypt(encrypted) == value) { "DPAPI migration verification failed" }
            encrypted
        }
    }

    @Synchronized
    override fun read(account: String): String? = delegate.read(account)?.let(::decrypt)

    private fun decrypt(value: String): String {
        require(value.startsWith(PREFIX)) { "Unprotected Windows secret" }
        val encrypted = Base64.getDecoder().decode(value.removePrefix(PREFIX))
        return String(protector.unprotect(encrypted), Charsets.UTF_8)
    }

    @Synchronized
    override fun write(
        account: String,
        value: String,
    ) = delegate.write(account, encrypt(value))

    @Synchronized
    override fun delete(account: String) = delegate.delete(account)

    private fun encrypt(value: String): String = PREFIX +
        Base64.getEncoder().encodeToString(protector.protect(value.toByteArray(Charsets.UTF_8)))

    private companion object {
        const val PREFIX = "dpapi:v1:"
    }
}
