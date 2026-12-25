package su.afk.yummy.tv.feature.comments.ui.tv.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.comments.ITvCommentsEntry
import su.afk.yummy.tv.feature.comments.ui.tv.navigator.CommentsNavRegistrar

val featureCommentsUiTvModule = module {
    factory { CommentsNavRegistrar() }
    factory<ITvCommentsEntry> { get<CommentsNavRegistrar>() }
}
