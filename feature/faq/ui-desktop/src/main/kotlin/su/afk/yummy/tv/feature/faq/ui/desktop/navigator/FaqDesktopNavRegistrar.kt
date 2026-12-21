package su.afk.yummy.tv.feature.faq.ui.desktop.navigator

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.di.appViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.faq.FaqViewModel
import su.afk.yummy.tv.feature.faq.IDesktopFaqEntry
import su.afk.yummy.tv.feature.faq.ui.desktop.FaqDesktopScreen
import su.afk.yummy.tv.feature.faq.navigator.FaqDestination

class FaqDesktopNavRegistrar : IDesktopFaqEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<FaqDestination> {
                val presenter = appViewModel<FaqViewModel>()
                val state by presenter.state.collectAsState()
                FaqDesktopScreen(state, presenter.effect, presenter::setEvent)
            }
        }
}
