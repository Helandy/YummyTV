package su.afk.yummy.tv.feature.comments.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.comments.ICommentsNavigator
import su.afk.yummy.tv.feature.comments.navigator.CommentsNavigator

val featureCommentsPresentationModule = module {
    includes(featureCommentsCommonPresentationModule)
    factory { CommentsNavigator() }
    single<ICommentsNavigator> { get<CommentsNavigator>() }
}
