package su.afk.yummy.tv.core.featuretoggle

import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.featuretoggle.api.FeatureFlags
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleProvider
import su.afk.yummy.tv.core.featuretoggle.api.VersionSupportChecker

internal class FeatureToggleVersionSupportChecker(
    private val featureToggleProvider: FeatureToggleProvider,
    private val versionName: String,
    private val analyticsTracker: AnalyticsTracker,
) : VersionSupportChecker {

    override fun isCurrentVersionSupported(): Boolean {
        val minSupportedVersion =
            featureToggleProvider.getString(FeatureFlags.minSupportedAppVersion)
        val isSupported = isVersionSupported(
            currentVersion = versionName,
            minSupportedVersion = minSupportedVersion,
        )
        analyticsTracker.log(TAG) {
            "Version support current=$versionName minSupported=$minSupportedVersion supported=$isSupported"
        }
        return isSupported
    }

    private fun isVersionSupported(
        currentVersion: String,
        minSupportedVersion: String,
    ): Boolean {
        val minParts = minSupportedVersion.toVersionParts()
        if (minParts.isEmpty()) return true

        val currentParts = currentVersion.toVersionParts()
        if (currentParts.isEmpty()) return true

        val length = maxOf(currentParts.size, minParts.size)
        for (index in 0 until length) {
            val current = currentParts.getOrElse(index) { 0 }
            val min = minParts.getOrElse(index) { 0 }
            if (current > min) return true
            if (current < min) return false
        }
        return true
    }

    private fun String.toVersionParts(): List<Int> =
        trim()
            .removePrefix("v")
            .split(Regex("[^0-9]+"))
            .mapNotNull { it.toIntOrNull() }

    private companion object {
        const val TAG = "FeatureToggles"
    }
}
