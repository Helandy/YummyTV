package su.afk.yummy.tv.di.feature.reviews.uimobile

import org.koin.dsl.module
import su.afk.yummy.tv.feature.reviews.IMobileReviewsEntry
import su.afk.yummy.tv.feature.reviews.mobile.navigator.ReviewsNavRegistrar

val featureReviewsUiMobileModule = module {
    factory { ReviewsNavRegistrar() }
    factory<IMobileReviewsEntry> { get<ReviewsNavRegistrar>() }
}
