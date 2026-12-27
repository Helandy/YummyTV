package su.afk.yummy.tv.feature.glossary.ui.desktop.navigator

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.di.appViewModel
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.glossary.GlossaryViewModel
import su.afk.yummy.tv.feature.glossary.IDesktopGlossaryEntry
import su.afk.yummy.tv.feature.glossary.ui.desktop.GlossaryDesktopScreen
import su.afk.yummy.tv.feature.glossary.navigator.GlossaryDestination

class GlossaryDesktopNavRegistrar : IDesktopGlossaryEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<GlossaryDestination> {
                val viewModel = appViewModel<GlossaryViewModel>()
                val state by viewModel.state.collectAsState()
                GlossaryDesktopScreen(state, viewModel.effect, viewModel::setEvent)
            }
        }
}
