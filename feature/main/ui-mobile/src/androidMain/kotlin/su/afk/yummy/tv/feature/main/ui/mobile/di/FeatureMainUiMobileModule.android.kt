package su.afk.yummy.tv.feature.main.ui.mobile.di

import org.koin.core.module.Module
import org.koin.dsl.module
import su.afk.yummy.tv.feature.main.ui.mobile.navigation.MobileKeyboardShortcuts

internal actual fun platformMainUiMobileModule(): Module = module {
    single { MobileKeyboardShortcuts(navManager = get()) }
}
