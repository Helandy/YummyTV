package su.afk.yummy.tv.feature.community.ui.mobile.navigator

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.designsystem.baseScreen.ScreenNavigator
import su.afk.yummy.tv.core.di.appViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.community.CommunityViewModel
import su.afk.yummy.tv.feature.community.IMobileCommunityEntry
import su.afk.yummy.tv.feature.community.navigator.CommunityDestination
import su.afk.yummy.tv.feature.community.ui.mobile.CommunityMobileScreen

class CommunityNavRegistrar : IMobileCommunityEntry {
    override fun register(
        builder: EntryProviderScope<NavKey>,
        nav: INavigationManager,
    ) = with(builder) {
        entry<CommunityDestination> {
            ScreenNavigator(appViewModel<CommunityViewModel>()) { state, effect, onEvent ->
                CommunityMobileScreen(state, effect, onEvent)
            }
        }
    }
}
