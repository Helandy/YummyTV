package su.afk.yummy.tv.core.preferences.settings.datastore

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import okio.IOException
import su.afk.yummy.tv.core.model.settings.YaniContentLanguage

/**
 * Единая KMP-точка доступа к `DataStore<Preferences>` настроек: платформенные фабрики
 * передают экземпляр хранилища (Android `Context.dataStore` / Desktop `PreferenceDataStoreFactory` / iOS),
 * а доменные хранилища работают только с этим классом в `commonMain`.
 */
internal class SettingsDataStore(
    private val dataStore: DataStore<Preferences>,
    val isDebugBuild: Boolean = false,
    private val resolveSystemLanguage: () -> YaniContentLanguage = { YaniContentLanguage.DEFAULT },
) {
    /** Подменяет повреждённый/нечитаемый DataStore пустыми настройками вместо падения потока. */
    val data: Flow<Preferences> = dataStore.data.catch { cause ->
        if (cause is IOException || cause is CorruptionException) {
            emit(emptyPreferences())
        } else {
            throw cause
        }
    }

    suspend fun edit(transform: suspend (MutablePreferences) -> Unit) {
        dataStore.edit(transform)
    }

    fun boolean(
        key: Preferences.Key<Boolean>,
        default: Boolean,
    ): Flow<Boolean> = data.map { prefs ->
        prefs[key]
            ?: default
    }

    fun string(key: Preferences.Key<String>): Flow<String> = data.map { prefs -> prefs[key].orEmpty() }

    fun int(
        key: Preferences.Key<Int>,
        default: Int = 0,
    ): Flow<Int> = data.map { prefs -> prefs[key] ?: default }

    fun stringSet(key: Preferences.Key<Set<String>>): Flow<Set<String>> = data.map { prefs -> prefs[key].orEmpty() }

    inline fun <reified T : Enum<T>> enumFlow(
        key: Preferences.Key<String>,
        default: T,
    ): Flow<T> = data.map { prefs -> prefs.enum(key, default) }

    suspend fun <T : Enum<T>> setEnum(
        key: Preferences.Key<String>,
        value: T,
    ) {
        edit { prefs -> prefs[key] = value.name }
    }

    suspend fun setBoolean(
        key: Preferences.Key<Boolean>,
        value: Boolean,
    ) {
        edit { prefs -> prefs[key] = value }
    }

    fun resolveSystemContentLanguage(): YaniContentLanguage = resolveSystemLanguage()
}
