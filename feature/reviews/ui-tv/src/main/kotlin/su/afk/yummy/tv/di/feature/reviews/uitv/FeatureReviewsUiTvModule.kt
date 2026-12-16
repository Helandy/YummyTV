package su.afk.yummy.tv.di.feature.reviews.uitv

import org.koin.dsl.module
import su.afk.yummy.tv.feature.reviews.ITvReviewsEntry
import su.afk.yummy.tv.feature.reviews.tv.navigator.ReviewsNavRegistrar

val featureReviewsUiTvModule = module {
    factory { ReviewsNavRegistrar() }
    factory<ITvReviewsEntry> { get<ReviewsNavRegistrar>() }
}
