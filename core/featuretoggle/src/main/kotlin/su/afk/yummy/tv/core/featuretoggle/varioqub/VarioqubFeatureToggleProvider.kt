package su.afk.yummy.tv.core.featuretoggle.varioqub

import com.yandex.varioqub.config.Varioqub
import su.afk.yummy.tv.core.featuretoggle.api.FeatureFlag
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleProvider

internal class VarioqubFeatureToggleProvider(
    private val featureToggleState: VarioqubFeatureToggleState,
) : FeatureToggleProvider {

    override fun isEnabled(flag: FeatureFlag.BooleanFlag): Boolean {
        if (!featureToggleState.isInitialized) return flag.defaultValue
        return runCatching {
            Varioqub.getBoolean(flag.key, flag.defaultValue)
        }.getOrDefault(flag.defaultValue)
    }

    override fun getString(flag: FeatureFlag.StringFlag): String {
        if (!featureToggleState.isInitialized) return flag.defaultValue
        return runCatching {
            Varioqub.getString(flag.key, flag.defaultValue)
        }.getOrDefault(flag.defaultValue)
    }
}
