package su.afk.yummy.tv.core.preferences.auth

import android.content.Context
import androidx.datastore.core.CorruptionException
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import su.afk.yummy.tv.core.preferences.settings.SettingsPreferenceKeys.yaniUserIdKey
import su.afk.yummy.tv.core.preferences.settings.datastore.dataStore
import java.io.IOException

private const val AUTH_PREFS_NAME = "yani_auth_secure_preferences"
private const val KEY_REFRESH_TOKEN = "refresh_token"
private const val KEY_SAVED_ACCOUNTS = "saved_accounts"

/**
 * Читает `yani_user_id` из `app_settings` без Hilt — для [android.app.backup.BackupAgent],
 * который Android может запускать без `Application.onCreate`.
 */
suspend fun readBackupProjectedUserId(context: Context): Int =
    context.applicationContext.dataStore.data
        .catch { cause ->
            if (cause is IOException || cause is CorruptionException) {
                emit(emptyPreferences())
            } else {
                throw cause
            }
        }
        .first()[yaniUserIdKey]
        ?.coerceAtLeast(0)
        ?: 0

/**
 * Возвращает владельца БД для миграции 71→72 из `BackupAgent`: берёт `yani_user_id`,
 * только если в зашифрованных auth-префах присутствует сохранённая сессия.
 */
suspend fun readBackupMigrationOwnerId(context: Context): Int {
    val appContext = context.applicationContext
    val prefs = appContext.getSharedPreferences(AUTH_PREFS_NAME, Context.MODE_PRIVATE)
    val hasAuthRecord = !prefs.getString(KEY_REFRESH_TOKEN, null).isNullOrBlank() ||
        !prefs.getString(KEY_SAVED_ACCOUNTS, null).isNullOrBlank()
    if (!hasAuthRecord) return 0
    return readBackupProjectedUserId(appContext)
}
