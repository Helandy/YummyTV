package su.afk.yummy.tv.external.s3mirror

import su.afk.yummy.tv.core.featuretoggle.api.FeatureFlags
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleProvider

/**
 * Разрешает эффективный список базовых URL статического S3/CDN-зеркала,
 * объединяя значение из сборки (`BuildConfig.S3_MIRROR_BASE_URL`) с удалённым переопределением из Varioqub (`s3_mirror_base_url`).
 */
class S3MirrorRuntimeConfig(
    private val builtInBaseUrl: String,
    private val featureToggleProvider: FeatureToggleProvider,
    private val builtInToken: String = "",
    private val builtInHeaderName: String = "",
) {
    fun effectiveBaseUrls(): List<String> {
        val remote = parseBaseUrls(featureToggleProvider.getString(FeatureFlags.s3MirrorBaseUrl))
        return remote.ifEmpty { parseBaseUrls(builtInBaseUrl) }
    }

    fun effectiveHeaderName(): String? =
        builtInHeaderName.trim().takeIf { it.isNotEmpty() }

    fun effectiveToken(): String? {
        val remote = featureToggleProvider.getString(FeatureFlags.s3MirrorToken).trim()
        if (remote.isNotEmpty()) return remote
        return builtInToken.trim().takeIf { it.isNotEmpty() }
    }

    internal companion object {
        fun parseBaseUrls(raw: String): List<String> = raw
            .split(',')
            .mapNotNull { normalizeBaseUrl(it) }
            .distinct()

        fun normalizeBaseUrl(raw: String): String? {
            val value = raw.trim().trimEnd('/')
            if (value.isEmpty() || value.any(Char::isWhitespace)) return null
            val schemeLen = when {
                value.startsWith("https://", ignoreCase = true) -> "https://".length
                value.startsWith("http://", ignoreCase = true) -> "http://".length
                else -> return null
            }
            if (value.length <= schemeLen) return null
            return value
        }
    }
}
