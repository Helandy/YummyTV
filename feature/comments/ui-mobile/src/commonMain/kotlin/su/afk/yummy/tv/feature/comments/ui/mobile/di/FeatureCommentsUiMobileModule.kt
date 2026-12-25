package su.afk.yummy.tv.feature.comments.ui.mobile.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.comments.IMobileCommentsEntry
import su.afk.yummy.tv.feature.comments.ui.mobile.navigator.CommentsNavRegistrar

val featureCommentsUiMobileModule = module {
    factory { CommentsNavRegistrar() }
    factory<IMobileCommentsEntry> { get<CommentsNavRegistrar>() }
}
