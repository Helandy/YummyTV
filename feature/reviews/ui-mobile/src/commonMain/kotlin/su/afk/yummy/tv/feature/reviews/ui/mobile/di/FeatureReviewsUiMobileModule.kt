package su.afk.yummy.tv.feature.reviews.ui.mobile.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.reviews.IMobileReviewsEntry
import su.afk.yummy.tv.feature.reviews.ui.mobile.navigator.ReviewsNavRegistrar

val featureReviewsUiMobileModule = module {
    factory { ReviewsNavRegistrar() }
    factory<IMobileReviewsEntry> { get<ReviewsNavRegistrar>() }
}
