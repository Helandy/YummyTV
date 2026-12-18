package su.afk.yummy.tv.data.settings.desktop

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okio.Path
import su.afk.yummy.tv.core.model.settings.YaniContentLanguage
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.auth.DesktopSecretStore
import su.afk.yummy.tv.core.preferences.auth.OsKeychainSecretStore
import su.afk.yummy.tv.core.preferences.settings.AppearanceSettingsStore
import su.afk.yummy.tv.core.preferences.settings.datastore.createDesktopPreferencesDataStore
import su.afk.yummy.tv.core.preferences.settings.datastore.defaultDesktopSettingsPath
import su.afk.yummy.tv.data.settings.repository.DefaultClientSettingsRepository
import su.afk.yummy.tv.domain.settings.model.ClientOptions
import su.afk.yummy.tv.domain.settings.repository.ClientSettingsRepository
import java.net.URI
import java.nio.file.Path as NioPath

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
    appearanceStore: AppearanceSettingsStore? = null,
    yaniAccountStore: YaniAccountSettingsStore? = null,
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

    val storedPalette = runBlocking { appearanceStore?.appTheme?.first() }
        ?.takeIf { it in ClientOptions.palettes }
        ?: initial.palette

    val storedLanguage = runBlocking { yaniAccountStore?.yaniContentLanguage?.first()?.apiCode }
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

    val options = ClientOptions(
        theme = stored[KEY_DESKTOP_THEME]?.takeIf { it in ClientOptions.themes } ?: initial.theme,
        palette = storedPalette,
        cardSize = (stored[KEY_DESKTOP_CARD_SIZE] ?: initial.cardSize).coerceIn(116, 280),
        posterSize = stored[KEY_DESKTOP_POSTER_SIZE]?.takeIf { it in ClientOptions.qualities } ?: initial.posterSize,
        language = storedLanguage,
        downloadFolder = stored[KEY_DESKTOP_DOWNLOAD_FOLDER] ?: initial.downloadFolder,
        mirrorBaseUrl = mirror,
        mirrorHeaderName = header,
        mirrorToken = storedMirrorToken,
        applicationToken = storedApplicationToken,
    )

    fun persist(next: ClientOptions) {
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
                prefs[KEY_DESKTOP_THEME] = next.theme
                prefs[KEY_DESKTOP_CARD_SIZE] = next.cardSize
                prefs[KEY_DESKTOP_POSTER_SIZE] = next.posterSize
                prefs[KEY_DESKTOP_DOWNLOAD_FOLDER] = next.downloadFolder
                prefs[KEY_DESKTOP_MIRROR_BASE_URL] = next.mirrorBaseUrl
                prefs[KEY_DESKTOP_MIRROR_HEADER_NAME] = next.mirrorHeaderName
            }
            appearanceStore?.setAppTheme(next.palette)
            val lang = YaniContentLanguage.entries.firstOrNull {
                it.apiCode.equals(next.language, ignoreCase = true)
            } ?: YaniContentLanguage.DEFAULT
            yaniAccountStore?.setYaniContentLanguage(lang)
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

    return DefaultClientSettingsRepository(options, ::persist) { block -> synchronized(lock, block) }
}

/** Упрощённая фабрика для тестов и изолированного пути `app_settings.preferences_pb`. */
fun createDesktopSettings(
    filePath: Path = defaultDesktopSettingsPath(),
    secretStore: DesktopSecretStore = OsKeychainSecretStore(),
    env: (String) -> String? = System::getenv,
): ClientSettingsRepository = createDesktopSettings(
    dataStore = createDesktopPreferencesDataStore(filePath),
    appearanceStore = null,
    yaniAccountStore = null,
    secretStore = secretStore,
    env = env,
)
