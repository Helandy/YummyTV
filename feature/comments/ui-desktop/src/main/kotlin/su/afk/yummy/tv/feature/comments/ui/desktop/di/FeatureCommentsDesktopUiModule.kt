package su.afk.yummy.tv.feature.comments.ui.desktop.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.comments.ICommentsNavigator
import su.afk.yummy.tv.feature.comments.IDesktopCommentsEntry
import su.afk.yummy.tv.feature.comments.ui.desktop.navigator.CommentsDesktopNavRegistrar
import su.afk.yummy.tv.feature.comments.navigator.CommentsNavigator

val featureCommentsDesktopUiModule = module {
    factory { CommentsDesktopNavRegistrar() }
    factory<IDesktopCommentsEntry> { get<CommentsDesktopNavRegistrar>() }
    factory { CommentsNavigator() }
    single<ICommentsNavigator> { get<CommentsNavigator>() }
}
