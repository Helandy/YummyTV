package su.afk.yummy.tv.core.featuretoggle.api

object DefaultFeatureToggleProvider : FeatureToggleProvider {
    override fun isEnabled(flag: FeatureFlag.BooleanFlag): Boolean = flag.defaultValue
    override fun getString(flag: FeatureFlag.StringFlag): String = flag.defaultValue
}
