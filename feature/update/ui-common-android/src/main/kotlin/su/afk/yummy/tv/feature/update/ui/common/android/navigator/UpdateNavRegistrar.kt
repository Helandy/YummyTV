package su.afk.yummy.tv.feature.update.ui.common.android.navigator

import su.afk.yummy.tv.core.di.appViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import su.afk.yummy.tv.core.designsystem.baseScreen.ScreenNavigator
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.update.UpdateViewModel
import su.afk.yummy.tv.feature.update.navigator.IUpdateEntry
import su.afk.yummy.tv.feature.update.navigator.UpdateDestination
import su.afk.yummy.tv.feature.update.ui.common.android.view.UpdateDialog

/** Регистрирует диалог обновления; экран общий для mobile и TV. */
class UpdateNavRegistrar() : IUpdateEntry {

    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<UpdateDestination> { dest ->
                val viewModel = appViewModel<UpdateViewModel>()

                ScreenNavigator(viewModel) { state, _, onEvent ->
                    UpdateDialog(dest = dest, status = state.status, onEvent = onEvent)
                }
            }
        }
}
