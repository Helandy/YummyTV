package su.afk.yummy.tv.core.featuretoggle.ios

import su.afk.yummy.tv.core.featuretoggle.FeatureToggleBackend

internal class IosVarioqubBackend(private val bridge: IosVarioqubBridge) : FeatureToggleBackend {

    override fun getBoolean(
        key: String,
        defaultValue: Boolean,
    ): Boolean = bridge.getBoolean(key = key, defaultValue = defaultValue)

    override fun getString(
        key: String,
        defaultValue: String,
    ): String = bridge.getString(key = key, defaultValue = defaultValue)
}
