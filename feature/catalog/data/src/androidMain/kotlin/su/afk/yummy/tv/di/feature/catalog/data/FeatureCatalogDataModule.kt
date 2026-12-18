package su.afk.yummy.tv.di.feature.catalog.data

import android.content.Context
import su.afk.yummy.tv.data.catalog.storage.searchHistoryDataStore

val featureCatalogDataModule = featureCatalogCommonDataModule { get<Context>().searchHistoryDataStore }
