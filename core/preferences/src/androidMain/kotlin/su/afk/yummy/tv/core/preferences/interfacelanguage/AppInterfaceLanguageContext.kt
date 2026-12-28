package su.afk.yummy.tv.core.preferences.interfacelanguage

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import android.os.StrictMode
import su.afk.yummy.tv.core.model.settings.AppInterfaceLanguage
import java.util.Locale

/**
 * Применяет выбранный язык интерфейса к контексту. Вызывается из `attachBaseContext`
 * Application и Activity: там Koin ещё недоступен, поэтому язык читается напрямую из SharedPreferences.
 * Своя подмена локали, а не AppCompatDelegate: она одинаково работает на любых версиях Android,
 * в том числе на ТВ-приставках ниже 13, где системный выбор языка приложения отсутствует.
 */
object AppInterfaceLanguageContext {

    internal const val PREFERENCES_NAME = "app_interface_language"
    internal const val LANGUAGE_KEY = "language"

    @Volatile
    private var cachedLanguage: AppInterfaceLanguage? = null

    internal fun updateCache(language: AppInterfaceLanguage) {
        cachedLanguage = language
    }

    internal fun read(context: Context): AppInterfaceLanguage {
        cachedLanguage?.let { return it }
        // Чтение необходимо синхронно в attachBaseContext (до инициализации Koin и создания Activity).
        // Ослабляем StrictMode только на первое обращение и кэшируем результат в памяти.
        val previousPolicy = StrictMode.allowThreadDiskReads()
        return try {
            AppInterfaceLanguage.fromPreferenceValue(
                context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
                    .getString(LANGUAGE_KEY, null),
            ).also { cachedLanguage = it }
        } finally {
            StrictMode.setThreadPolicy(previousPolicy)
        }
    }

    /** Контекст с локалью выбранного языка; для «как в системе» возвращает [base] без изменений. */
    fun wrap(base: Context): Context {
        val tag = read(base).languageTag ?: return base
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val configuration = Configuration(base.resources.configuration)
        configuration.setLocales(LocaleList(locale))
        return base.createConfigurationContext(configuration)
    }
}
