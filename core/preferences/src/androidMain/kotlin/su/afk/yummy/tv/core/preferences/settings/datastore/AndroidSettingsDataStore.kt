package su.afk.yummy.tv.core.preferences.settings.datastore

import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import su.afk.yummy.tv.core.model.settings.YaniContentLanguage

internal val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "app_settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

internal fun createAndroidSettingsDataStore(context: Context): SettingsDataStore = SettingsDataStore(
    dataStore = context.dataStore,
    isDebugBuild = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0,
    resolveSystemLanguage = {
        val languageCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            context.resources.configuration.locales.get(0)?.language
        } else {
            @Suppress("DEPRECATION")
            context.resources.configuration.locale?.language
        }
        YaniContentLanguage.entries.firstOrNull {
            it.apiCode.equals(languageCode, ignoreCase = true)
        } ?: YaniContentLanguage.DEFAULT
    },
)

internal fun androidInstallTimeProvider(context: Context): () -> Long = {
    runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).firstInstallTime
    }.getOrDefault(System.currentTimeMillis())
}
