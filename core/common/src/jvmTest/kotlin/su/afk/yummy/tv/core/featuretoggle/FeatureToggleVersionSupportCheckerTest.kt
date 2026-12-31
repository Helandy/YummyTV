package su.afk.yummy.tv.core.featuretoggle

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import su.afk.yummy.tv.core.analytics.api.NoOpAnalyticsTracker
import su.afk.yummy.tv.core.featuretoggle.api.FeatureFlag
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleProvider

class FeatureToggleVersionSupportCheckerTest {
    @Test
    fun minimumVersionUsesNumericPartsAndAcceptsMissingConfiguration() {
        assertTrue(supported("v1.20-beta", "1.20"))
        assertTrue(supported("1.2", ""))
        assertFalse(supported("1.2", "1.10"))
        assertFalse(supported("1.20", "1.20.1"))
    }

    private fun supported(
        current: String,
        minimum: String,
    ): Boolean {
        val provider = object : FeatureToggleProvider {
            override fun isEnabled(flag: FeatureFlag.BooleanFlag) = flag.defaultValue
            override fun getString(flag: FeatureFlag.StringFlag) = minimum
        }
        return FeatureToggleVersionSupportChecker(provider, current, NoOpAnalyticsTracker).isCurrentVersionSupported()
    }
}
