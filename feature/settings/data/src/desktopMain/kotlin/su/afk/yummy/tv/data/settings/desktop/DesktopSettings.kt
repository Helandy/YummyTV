// Синхронный доступ к настройкам на старте Desktop.
@file:Suppress("ForbiddenImport")

package su.afk.yummy.tv.data.settings.desktop

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okio.Path
import su.afk.yummy.tv.core.model.settings.YaniContentLanguage
import su.afk.yummy.tv.core.preferences.auth.DesktopSecretStore
import su.afk.yummy.tv.core.preferences.auth.OsKeychainSecretStore
import su.afk.yummy.tv.core.preferences.settings.datastore.createDesktopPreferencesDataStore
import su.afk.yummy.tv.core.preferences.settings.datastore.defaultDesktopSettingsPath
import su.afk.yummy.tv.data.settings.repository.DefaultClientSettingsRepository
import su.afk.yummy.tv.domain.settings.model.ClientOptions
import su.afk.yummy.tv.domain.settings.model.toClientTheme
import su.afk.yummy.tv.domain.settings.repository.ClientPreferencesRepository
import su.afk.yummy.tv.domain.settings.repository.ClientSettingsRepository
import java.net.URI
import java.nio.file.Path as NioPath

private val KEY_INTERFACE_LANGUAGE = stringPreferencesKey("desktop_interface_language")
private val KEY_DESKTOP_THEME = stringPreferencesKey("desktop_theme")
private val KEY_DESKTOP_CARD_SIZE = intPreferencesKey("desktop_card_size")
private val KEY_DESKTOP_POSTER_SIZE = stringPreferencesKey("desktop_poster_size")
private val KEY_DESKTOP_DOWNLOAD_FOLDER = stringPreferencesKey("desktop_download_folder")
private val KEY_DESKTOP_MIRROR_BASE_URL = stringPreferencesKey("desktop_mirror_base_url")
private val KEY_DESKTOP_MIRROR_HEADER_NAME = stringPreferencesKey("desktop_mirror_header_name")

private const val KEYCHAIN_MIRROR_TOKEN = "desktop_mirror_token"
private const val KEYCHAIN_APPLICATION_TOKEN = "yani_application_token"

/**
 * Единая точка хранения настроек Desktop поверх `core:preferences` (`app_settings.preferences_pb`)
 * и системной связки ключей [DesktopSecretStore] для токенов.
 */
fun createDesktopSettings(
    dataStore: DataStore<Preferences>,
    preferences: ClientPreferencesRepository? = null,
    scope: CoroutineScope? = null,
    secretStore: DesktopSecretStore = OsKeychainSecretStore(),
    env: (String) -> String? = System::getenv,
): ClientSettingsRepository {
    val lock = Any()
    val stored = runBlocking { dataStore.data.first() }
    val initial = ClientOptions(
        downloadFolder = NioPath.of(System.getProperty("user.home"), "Downloads", "YummyTV").toString(),
    )
    val mirror = stored[KEY_DESKTOP_MIRROR_BASE_URL] ?: env("YUMMYTV_S3_MIRROR_BASE_URL").orEmpty()
    val header = stored[KEY_DESKTOP_MIRROR_HEADER_NAME] ?: env("YUMMYTV_S3_MIRROR_HEADER_NAME").orEmpty()

    val shared = runBlocking { preferences?.read() }
    val storedPalette = shared?.palette
        ?.takeIf { it in ClientOptions.palettes }
        ?: initial.palette

    val storedLanguage = shared?.language?.apiCode
        ?.takeIf { it in ClientOptions.languages }
        ?: initial.language

    val storedMirrorToken = secretStore.read(KEYCHAIN_MIRROR_TOKEN).orEmpty().ifBlank {
        // Токен окружения применяем только к исходному адресу и имени заголовка.
        if (mirror == env("YUMMYTV_S3_MIRROR_BASE_URL") && header == env("YUMMYTV_S3_MIRROR_HEADER_NAME")) {
            env("YUMMYTV_S3_MIRROR_TOKEN").orEmpty()
        } else {
            ""
        }
    }
    val storedApplicationToken = secretStore.read(KEYCHAIN_APPLICATION_TOKEN).orEmpty().ifBlank {
        env("YUMMYTV_YANI_APPLICATION_TOKEN").orEmpty()
    }

    val legacyTheme = stored[KEY_DESKTOP_THEME]?.takeIf { it in ClientOptions.themes }
    val options = ClientOptions(
        theme = legacyTheme ?: shared?.background?.toClientTheme() ?: initial.theme,
        palette = storedPalette,
        cardSize = (stored[KEY_DESKTOP_CARD_SIZE] ?: initial.cardSize).coerceIn(116, 280),
        posterSize = stored[KEY_DESKTOP_POSTER_SIZE]?.takeIf { it in ClientOptions.qualities } ?: initial.posterSize,
        language = storedLanguage,
        interfaceLanguage = stored[KEY_INTERFACE_LANGUAGE]?.takeIf { it in ClientOptions.interfaceLanguages }
            ?: initial.interfaceLanguage,
        downloadFolder = stored[KEY_DESKTOP_DOWNLOAD_FOLDER] ?: initial.downloadFolder,
        mirrorBaseUrl = mirror,
        mirrorHeaderName = header,
        mirrorToken = storedMirrorToken,
        applicationToken = storedApplicationToken,
    )

    // Переносим старый ключ только после успешной записи в общее хранилище.
    if (preferences != null && legacyTheme != null) {
        runBlocking {
            preferences.update(background = options.backgroundStyle())
            dataStore.edit { it.remove(KEY_DESKTOP_THEME) }
        }
    }

    fun persist(
        previous: ClientOptions,
        next: ClientOptions,
    ) {
        require(NioPath.of(next.downloadFolder).isAbsolute)
        if (next.mirrorBaseUrl.isNotBlank()) {
            val url = URI.create(next.mirrorBaseUrl)
            require(
                url.scheme == "https" &&
                    !url.host.isNullOrBlank() &&
                    url.rawUserInfo == null &&
                    url.rawQuery == null &&
                    url.rawFragment == null,
            )
        }
        runBlocking {
            dataStore.edit { prefs ->
                if (preferences == null) prefs[KEY_DESKTOP_THEME] = next.theme
                prefs[KEY_INTERFACE_LANGUAGE] = next.interfaceLanguage
                prefs[KEY_DESKTOP_CARD_SIZE] = next.cardSize
                prefs[KEY_DESKTOP_POSTER_SIZE] = next.posterSize
                prefs[KEY_DESKTOP_DOWNLOAD_FOLDER] = next.downloadFolder
                prefs[KEY_DESKTOP_MIRROR_BASE_URL] = next.mirrorBaseUrl
                prefs[KEY_DESKTOP_MIRROR_HEADER_NAME] = next.mirrorHeaderName
            }
            preferences?.update(
                palette = next.palette.takeIf { it != previous.palette },
                background = next.backgroundStyle().takeIf { previous.theme != next.theme },
                language = YaniContentLanguage.entries.first { it.apiCode == next.language }
                    .takeIf { previous.language != next.language },
            )
        }
        if (next.mirrorToken.isBlank()) {
            secretStore.delete(KEYCHAIN_MIRROR_TOKEN)
        } else {
            secretStore.write(KEYCHAIN_MIRROR_TOKEN, next.mirrorToken)
        }
        if (next.applicationToken.isBlank()) {
            secretStore.delete(KEYCHAIN_APPLICATION_TOKEN)
        } else {
            secretStore.write(KEYCHAIN_APPLICATION_TOKEN, next.applicationToken)
        }
    }

    return DefaultClientSettingsRepository(
        initial = options,
        persist = ::persist,
        exclusive = { block -> synchronized(lock, block) },
        sharedPreferences = preferences?.changes,
        scope = scope,
    )
}

/** Упрощённая фабрика для тестов и изолированного пути `app_settings.preferences_pb`. */
fun createDesktopSettings(
    filePath: Path = defaultDesktopSettingsPath(),
    secretStore: DesktopSecretStore = OsKeychainSecretStore(),
    env: (String) -> String? = System::getenv,
): ClientSettingsRepository = createDesktopSettings(
    dataStore = createDesktopPreferencesDataStore(filePath),
    preferences = null,
    secretStore = secretStore,
    env = env,
)
