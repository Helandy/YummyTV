package su.afk.yummy.tv.core.preferences.auth

import su.afk.yummy.tv.core.preferences.api.TokenStorageMode

/** Фабрика шифров для [AuthTokenStorage]; вынесена в DI ради подмены в тестах. */
internal fun interface TokenCipherFactory {
    fun create(mode: TokenStorageMode): TokenCipher
}

internal class DefaultTokenCipherFactory() : TokenCipherFactory {
    override fun create(mode: TokenStorageMode): TokenCipher = when (mode) {
        TokenStorageMode.KEYSTORE -> KeystoreTokenCipher()
        TokenStorageMode.FALLBACK -> FallbackTokenCipher()
    }
}
