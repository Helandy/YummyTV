package su.afk.yummy.tv.feature.pages.ui.mobile.navigator

import su.afk.yummy.tv.core.di.appViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.designsystem.baseScreen.ScreenNavigator
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.pages.IMobileSitePagesEntry
import su.afk.yummy.tv.feature.pages.SitePagesViewModel
import su.afk.yummy.tv.feature.pages.ui.mobile.SitePagesMobileScreen
import su.afk.yummy.tv.feature.pages.navigator.SitePagesDestination

class SitePagesNavRegistrar() : IMobileSitePagesEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<SitePagesDestination> {
                ScreenNavigator(appViewModel<SitePagesViewModel>()) { state, effect, onEvent ->
                    SitePagesMobileScreen(state, effect, onEvent)
                }
            }
        }
}
