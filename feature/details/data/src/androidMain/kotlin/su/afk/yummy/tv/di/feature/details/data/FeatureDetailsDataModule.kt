package su.afk.yummy.tv.di.feature.details.data

import org.koin.dsl.module

val featureDetailsDataModule = module {
    includes(featureDetailsCommonDataModule, featureDetailsThumbnailDataModule)
}
