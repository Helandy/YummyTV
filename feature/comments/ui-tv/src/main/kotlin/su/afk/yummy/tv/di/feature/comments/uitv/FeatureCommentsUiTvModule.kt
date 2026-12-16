package su.afk.yummy.tv.di.feature.comments.uitv

import org.koin.dsl.module
import su.afk.yummy.tv.feature.comments.ITvCommentsEntry
import su.afk.yummy.tv.feature.comments.tv.navigator.CommentsNavRegistrar

val featureCommentsUiTvModule = module {
    factory { CommentsNavRegistrar() }
    factory<ITvCommentsEntry> { get<CommentsNavRegistrar>() }
}
