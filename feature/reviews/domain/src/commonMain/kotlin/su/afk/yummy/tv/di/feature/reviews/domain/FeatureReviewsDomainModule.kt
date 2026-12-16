package su.afk.yummy.tv.di.feature.reviews.domain

import org.koin.dsl.module
import su.afk.yummy.tv.domain.reviews.usecase.DeleteReviewUseCase
import su.afk.yummy.tv.domain.reviews.usecase.GetAnimeReviewsUseCase
import su.afk.yummy.tv.domain.reviews.usecase.GetReviewDetailsUseCase
import su.afk.yummy.tv.domain.reviews.usecase.GetReviewFeedUseCase
import su.afk.yummy.tv.domain.reviews.usecase.VoteReviewUseCase

val featureReviewsDomainModule = module {
    factory { DeleteReviewUseCase(repository = get(), mutationNotifier = get()) }
    factory { GetAnimeReviewsUseCase(repository = get()) }
    factory { GetReviewDetailsUseCase(repository = get()) }
    factory { GetReviewFeedUseCase(repository = get()) }
    factory { VoteReviewUseCase(repository = get(), mutationNotifier = get()) }
}
