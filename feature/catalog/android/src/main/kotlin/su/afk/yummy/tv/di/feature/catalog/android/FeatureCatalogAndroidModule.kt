package su.afk.yummy.tv.di.feature.catalog.android

import org.koin.dsl.module
import su.afk.yummy.tv.feature.catalog.android.SystemSearchIntentHandler

val featureCatalogAndroidModule = module {
    factory { SystemSearchIntentHandler(nav = get(), searchNavigator = get()) }
}
