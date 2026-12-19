package su.afk.yummy.tv.feature.main.desktop.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import org.koin.core.Koin
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.feature.main.desktop.handler.DesktopAppController
import su.afk.yummy.tv.feature.main.desktop.view.ErrorDesktopScreen
import su.afk.yummy.tv.feature.main.desktop.view.desktopViewModel
import su.afk.yummy.tv.feature.settings.DesktopPreferencesViewModel
import su.afk.yummy.tv.feature.settings.ReleaseHistoryViewModel
import su.afk.yummy.tv.feature.settings.desktop.SettingsStructureDesktopScreen
import su.afk.yummy.tv.feature.settings.desktop.SettingsStructureKind
import su.afk.yummy.tv.feature.update.desktop.UpdateDesktopScreen

@Composable
internal fun UpdateRoute(controller: DesktopAppController, koin: Koin) {
    val history = desktopViewModel { koin.get<ReleaseHistoryViewModel>() }
    UpdateDesktopScreen(
        destination = checkNotNull(controller.openUpdate),
        status = history.state.collectAsState().value,
        check = history.update.collectAsState().value,
        onCheck = history::checkVersion,
        onLoad = history::load,
        onBack = controller::navigateBack,
    )
}

@Composable
internal fun ErrorRoute(controller: DesktopAppController, koin: Koin) {
    val error = checkNotNull(controller.openError)
    val retryAction: (() -> Unit)? = error.retryKey?.let { retryKey ->
        {
            controller.navigateBack()
            koin.get<RetryStorage>().consume(retryKey)?.invoke()
        }
    }
    ErrorDesktopScreen(
        error = error,
        onBack = controller::navigateBack,
        onRetry = retryAction,
    )
}

@Composable
internal fun SettingsStructureRoute(controller: DesktopAppController, koin: Koin) {
    val routeKind = when {
        controller.isSettingsHomeBlocksOpen -> SettingsStructureKind.HOME_BLOCKS
        controller.isSettingsDetailsSectionsOpen -> SettingsStructureKind.DETAILS_SECTIONS
        else -> SettingsStructureKind.LIBRARY_TAB_ORDER
    }
    SettingsStructureDesktopScreen(
        kind = routeKind,
        settings = desktopViewModel { koin.get<DesktopPreferencesViewModel>() },
        onBack = controller::navigateBack,
    )
}
