package su.afk.yummy.tv.feature.glossary.ui.mobile.navigator

import su.afk.yummy.tv.core.di.appViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.designsystem.baseScreen.ScreenNavigator
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.glossary.GlossaryViewModel
import su.afk.yummy.tv.feature.glossary.IMobileGlossaryEntry
import su.afk.yummy.tv.feature.glossary.ui.mobile.GlossaryMobileScreen
import su.afk.yummy.tv.feature.glossary.navigator.GlossaryDestination

class GlossaryNavRegistrar() : IMobileGlossaryEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<GlossaryDestination> {
                val vm = appViewModel<GlossaryViewModel>()
                ScreenNavigator(vm) { state, effect, onEvent ->
                    GlossaryMobileScreen(state, effect, onEvent)
                }
            }
        }
}
