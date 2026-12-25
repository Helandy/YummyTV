package su.afk.yummy.tv.data.catalog.storage

import androidx.datastore.preferences.core.stringPreferencesKey

/** Запросы хранятся JSON-массивом: порядок важен, а `stringSet` его не сохраняет. */
internal val searchHistoryKey = stringPreferencesKey("queries")
