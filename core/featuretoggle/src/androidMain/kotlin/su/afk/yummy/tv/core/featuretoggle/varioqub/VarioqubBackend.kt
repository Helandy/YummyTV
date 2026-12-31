package su.afk.yummy.tv.core.featuretoggle.varioqub

import com.yandex.varioqub.config.Varioqub
import su.afk.yummy.tv.core.featuretoggle.FeatureToggleBackend

internal object VarioqubBackend : FeatureToggleBackend {

    override fun getBoolean(
        key: String,
        defaultValue: Boolean,
    ): Boolean = Varioqub.getBoolean(key, defaultValue)

    override fun getString(
        key: String,
        defaultValue: String,
    ): String = Varioqub.getString(key, defaultValue)
}
