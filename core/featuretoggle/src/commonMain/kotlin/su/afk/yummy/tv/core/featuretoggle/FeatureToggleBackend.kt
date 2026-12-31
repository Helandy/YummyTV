package su.afk.yummy.tv.core.featuretoggle

/**
 * Минимальный платформенный порт чтения значений фича-флагов.
 * На Android реализуется поверх Varioqub Android SDK, на iOS — поверх Swift-моста к Varioqub iOS SDK.
 */
internal interface FeatureToggleBackend {
    fun getBoolean(
        key: String,
        defaultValue: Boolean,
    ): Boolean

    fun getString(
        key: String,
        defaultValue: String,
    ): String
}
