package su.afk.yummy.tv.di.feature.bloggers.domain

import org.koin.dsl.module
import su.afk.yummy.tv.domain.bloggers.usecase.CachedBloggerVideosUseCase
import su.afk.yummy.tv.domain.bloggers.usecase.GetAnimeBloggerVideosUseCase
import su.afk.yummy.tv.domain.bloggers.usecase.GetBloggerDetailsUseCase
import su.afk.yummy.tv.domain.bloggers.usecase.GetBloggerVideoDetailsUseCase
import su.afk.yummy.tv.domain.bloggers.usecase.GetBloggerVideosUseCase
import su.afk.yummy.tv.domain.bloggers.usecase.GetBloggersDirectoryUseCase
import su.afk.yummy.tv.domain.bloggers.usecase.SetBloggerSubscribedUseCase
import su.afk.yummy.tv.domain.bloggers.usecase.SetBloggerVideoVoteUseCase

val featureBloggersDomainModule = module {
    factory { CachedBloggerVideosUseCase(repository = get()) }
    factory { GetAnimeBloggerVideosUseCase(repository = get()) }
    factory { GetBloggerDetailsUseCase(repository = get()) }
    factory { GetBloggerVideoDetailsUseCase(repository = get()) }
    factory { GetBloggerVideosUseCase(repository = get()) }
    factory { GetBloggersDirectoryUseCase(repository = get()) }
    factory { SetBloggerSubscribedUseCase(repository = get()) }
    factory { SetBloggerVideoVoteUseCase(repository = get()) }
}
