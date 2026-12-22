package su.afk.yummy.tv.di.feature.posts.domain

import org.koin.dsl.module
import su.afk.yummy.tv.domain.posts.usecase.CachedPostsUseCase
import su.afk.yummy.tv.domain.posts.usecase.GetPostCategoriesUseCase
import su.afk.yummy.tv.domain.posts.usecase.GetPostDetailsUseCase
import su.afk.yummy.tv.domain.posts.usecase.GetPostsUseCase
import su.afk.yummy.tv.domain.posts.usecase.RemovePostVoteUseCase
import su.afk.yummy.tv.domain.posts.usecase.VotePostUseCase

val featurePostsDomainModule = module {
    factory { CachedPostsUseCase(repository = get()) }
    factory { GetPostCategoriesUseCase(repository = get()) }
    factory { GetPostDetailsUseCase(repository = get()) }
    factory { GetPostsUseCase(repository = get()) }
    factory { RemovePostVoteUseCase(repository = get()) }
    factory { VotePostUseCase(repository = get()) }
}
