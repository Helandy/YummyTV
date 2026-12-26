package su.afk.yummy.tv.core.featuretoggle

import su.afk.yummy.tv.core.featuretoggle.api.FeatureFlag
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleProvider

internal class DelegatingFeatureToggleProvider(
    private val backend: FeatureToggleBackend,
    private val featureToggleState: FeatureToggleState,
) : FeatureToggleProvider {

    override fun isEnabled(flag: FeatureFlag.BooleanFlag): Boolean {
        if (!featureToggleState.isInitialized) return flag.defaultValue
        return runCatching {
            backend.getBoolean(flag.key, flag.defaultValue)
        }.getOrDefault(flag.defaultValue)
    }

    override fun getString(flag: FeatureFlag.StringFlag): String {
        if (!featureToggleState.isInitialized) return flag.defaultValue
        return runCatching {
            backend.getString(flag.key, flag.defaultValue)
        }.getOrDefault(flag.defaultValue)
    }
}
