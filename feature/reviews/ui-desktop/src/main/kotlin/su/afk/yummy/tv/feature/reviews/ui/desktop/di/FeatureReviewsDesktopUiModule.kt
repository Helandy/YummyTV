package su.afk.yummy.tv.feature.reviews.ui.desktop.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.reviews.IDesktopReviewsEntry
import su.afk.yummy.tv.feature.reviews.IReviewsNavigator
import su.afk.yummy.tv.feature.reviews.ui.desktop.navigator.ReviewsDesktopNavRegistrar
import su.afk.yummy.tv.feature.reviews.navigator.ReviewsNavigator

val featureReviewsDesktopUiModule = module {
    factory { ReviewsDesktopNavRegistrar() }
    factory<IDesktopReviewsEntry> { get<ReviewsDesktopNavRegistrar>() }
    factory { ReviewsNavigator() }
    single<IReviewsNavigator> { get<ReviewsNavigator>() }
}
