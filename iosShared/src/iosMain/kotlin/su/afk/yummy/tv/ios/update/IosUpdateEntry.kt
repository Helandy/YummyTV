package su.afk.yummy.tv.ios.update

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.analytics.utils.analyticsParamsOf
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.platformactions.PlatformActions
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.domain.update.usecase.GetAppReleaseHistoryUseCase
import su.afk.yummy.tv.feature.update.navigator.IUpdateEntry
import su.afk.yummy.tv.feature.update.navigator.UpdateDestination

internal class IosUpdateEntry(
    private val platformActions: PlatformActions,
    private val analyticsTracker: AnalyticsTracker,
    private val getAppReleaseHistory: GetAppReleaseHistoryUseCase,
    private val settingsStore: SettingsStore,
    private val versionName: String,
) : IUpdateEntry {

    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<UpdateDestination> { dest ->
                if (dest.version.isBlank()) {
                    IosReleaseHistoryScreen(
                        onBack = { nav.back() },
                        getAppReleaseHistory = getAppReleaseHistory,
                        settingsStore = settingsStore,
                        versionName = versionName,
                    )
                } else {
                    IosUpdateScreen(
                        dest = dest,
                        onPrimaryAction = {
                            trackAction(ACTION_CONFIRM, dest.version)
                            platformActions.openUrl(dest.apkUrl)
                        },
                        onOpenReleases = {
                            trackAction(ACTION_CONFIRM, dest.version)
                            platformActions.openUrl(GITHUB_RELEASES_URL)
                        },
                        onDismiss = {
                            if (dest.required) return@IosUpdateScreen
                            trackAction(ACTION_DISMISS, dest.version)
                            nav.back()
                        },
                    )
                }
            }
        }

    private fun trackAction(action: String, version: String) {
        analyticsTracker.track(
            EVENT_UPDATE_ACTION,
            mapOf(PARAM_SCREEN to SCREEN_UPDATE, PARAM_ACTION to action) +
                analyticsParamsOf(PARAM_VERSION to version.takeIf { it.isNotBlank() }),
        )
    }

    private companion object {
        const val GITHUB_RELEASES_URL = "https://github.com/Helandy/YummyTV/releases/latest"
        const val EVENT_UPDATE_ACTION = "update_action"
        const val ACTION_CONFIRM = "confirm"
        const val ACTION_DISMISS = "dismiss"
        const val PARAM_SCREEN = "screen"
        const val PARAM_ACTION = "action"
        const val PARAM_VERSION = "version"
        const val SCREEN_UPDATE = "update"
    }
}
