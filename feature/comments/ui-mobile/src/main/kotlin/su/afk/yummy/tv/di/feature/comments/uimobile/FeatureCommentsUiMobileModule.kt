package su.afk.yummy.tv.di.feature.comments.uimobile

import org.koin.dsl.module
import su.afk.yummy.tv.feature.comments.IMobileCommentsEntry
import su.afk.yummy.tv.feature.comments.mobile.navigator.CommentsNavRegistrar

val featureCommentsUiMobileModule = module {
    factory { CommentsNavRegistrar() }
    factory<IMobileCommentsEntry> { get<CommentsNavRegistrar>() }
}
