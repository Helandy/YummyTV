package su.afk.yummy.tv.feature.reviews.ui.tv.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.reviews.ITvReviewsEntry
import su.afk.yummy.tv.feature.reviews.ui.tv.navigator.ReviewsNavRegistrar

val featureReviewsUiTvModule = module {
    factory { ReviewsNavRegistrar() }
    factory<ITvReviewsEntry> { get<ReviewsNavRegistrar>() }
}
