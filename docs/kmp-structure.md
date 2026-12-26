# Структура KMP-проекта YummyTV

Документ описывает актуальное устройство Kotlin Multiplatform (KMP) в репозитории: целевые
платформы, раскладку модулей и source sets, граф Koin, работу с сетью, кэшем, настройками, Keychain,
навигацией и текущий паритет экранов Android vs Desktop.

Связанные документы:

- [architecture.md](architecture.md) — общие слои и правила зависимостей фич.

---

## 1. Целевые платформы и точки входа

| Платформа                                 | Точка входа                                                   | Сборка                                                    | UI-слой                                                                           |
|-------------------------------------------|---------------------------------------------------------------|-----------------------------------------------------------|-----------------------------------------------------------------------------------|
| **Android Mobile & TV**                   | `:app` (`YummyTvApplication`, `MobileActivity`, `TvActivity`) | `:app:assembleDebug`                                      | `:feature:*:ui-mobile`, `:feature:*:ui-tv`, `:feature:*:ui-common-android`                |
| **JVM Desktop (macOS / Linux / Windows)** | `:desktopApp` (`su.afk.yummy.tv.desktop.MainKt`)              | `:desktopApp:run`, `:desktopApp:packageDmg`               | `:feature:main:ui-desktop`, `:feature:*:ui-desktop`, `:core:designsystem-desktop` |
| **iOS (`iosApp` + `:iosShared`)**         | `:iosShared` (`MainViewController`, `IosApp`) + SwiftUI `iosApp` | `:iosShared:assembleIosReleaseIpa`, `:iosShared:iosSimulatorArm64Test` | Все 22 `:feature:*:ui-mobile` (Compose Multiplatform), нативный `AVPlayer`        |

### Конвенционные плагины

| Плагин | Платформы и назначение |
|---|---|
| `yummytv.kmp.library` | Android, Desktop JVM, iosArm64 и iosSimulatorArm64. Библиотеки фич и core. |
| `yummytv.kmp.mobile.compose` | Android и iOS (`iosArm64`, `iosSimulatorArm64`) с Compose Multiplatform. Все 22 `:feature:*:ui-mobile`. |
| `yummytv.kmp.jvm` | Android и Desktop с общим `jvmMain`. Сетевые источники и плеер с JVM-зависимостями. |
| `yummytv.kmp.domain` | Единый JVM-таргет для Android и Desktop и два таргета iOS. Контракты и сценарии предметной области. |
| `yummytv.desktop.compose` | JVM и Compose Desktop. Экраны и регистрация маршрутов в `src/main`. |

Плагины определены в [build-logic](../build-logic/src/main/kotlin/su/afk/yummy/tv/buildlogic/KmpLibraryPlugin.kt).
Чистые JVM-модули используют `kotlin.jvm`, включая `:feature:player:extractor` и `:feature:player:desktop-engine`.

- `commonMain` / `commonTest` — платформонезависимые модели, контракты, репозитории, use cases,
  ViewModel/Handler, Koin-модули.
- `jvmMain` / `jvmTest` — код, общий для Android и Desktop (JVM-утилиты `java.net`, `Calendar`,
  `MessageDigest` и др.).
- `androidMain` / `androidHostTest` — Android-специфичные фабрики, Room/DataStore-провайдеры,
  WorkManager, системные службы, Navigation3-регистрации.
- `desktopMain` / `desktopTest` — Desktop-реализации (OS Keychain, DataStore в `~/.yummytv`, Room
  `BundledSQLiteDriver`, встроенный VLC (`libvlc`)).
- `iosMain` — iOS-реализации (Keychain + iCloud Keychain backup, `NSUserDefaults`, Room `BundledSQLiteDriver`, Ktor Darwin, `AVPlayer` + PiP/AirPlay/субтитры, `WKWebView` для трейлеров, Bonjour + QR-сканер, `IosPendingMutationSyncScheduler`, `IosStorageInspector`, `IosDiagnosticLogStore`, мосты AppMetrica/Varioqub). См. [ios-build.md](ios-build.md).

```mermaid
flowchart TD
    APP[":app (Android Mobile + TV)"]
    DESK[":desktopApp (JVM Desktop)"]

    UI_M[":feature:*:ui-mobile / ui-tv"]
    UI_D[":feature:*:ui-desktop + :feature:main:ui-desktop"]

    PRES[":feature:*:presentation (commonMain + androidMain)"]
    DOM[":feature:*:domain (commonMain / JVM)"]
    DATA[":feature:*:data (commonMain + androidMain / desktopMain)"]

    CORE_KMP["Core KMP: model, common, mvi, error:api, navigation, network:transport, preferences, storage, designsystem-theme"]
    CORE_AND["Core Android: network, designsystem, deeplink, featuretoggle, analytics, tv, utils"]
    CORE_DESK["Core Desktop: designsystem-desktop, player:desktop-engine"]

    APP --> UI_M --> PRES
    APP --> CORE_AND
    DESK --> UI_D --> PRES
    DESK --> CORE_DESK

    PRES --> DOM
    DATA --> DOM
    DATA --> CORE_KMP
    PRES --> CORE_KMP
```

---

## 2. Структура `core/*`

### KMP-модули (общие для Android, Desktop и iOS)

| Модуль                     | Назначение                                                                                                                                                | Платформенные особенности                                                                                                                                            |
|----------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `:core:common`             | Корутины (`runSuspendCatching`, `AppClock`), базовые утилиты                                                                                              | `jvmMain` для JVM-специфичных хелперов                                                                                                                               |
| `:core:model`              | Доменные модели, `ErrorItem`, `PendingMutationFlusher`, модели настроек (`AppTheme`, `YaniContentLanguage`, `LibrarySort` и др.)                          | `commonMain` + `jvmMain`                                                                                                                                             |
| `:core:mvi`                | `BaseViewModel`, `UiState`, `UiEvent`, `UiEffect`                                                                                                         | `commonMain`                                                                                                                                                         |
| `:core:error:api`          | Контракты `ErrorHandler`, `RetryStorage`                                                                                                                  | `commonMain`                                                                                                                                                         |
| `:core:navigation`         | `INavigationManager`, Navigation3-контракты                                                                                                               | `commonMain` + `androidMain`                                                                                                                                         |
| `:core:network:transport`  | Базовый Ktor `platformClient()`, `YaniApiJson`, `YaniClientProvider`, `YaniMirrorFallback`                                                                | Движок по платформе: OkHttp / CIO / Darwin                                                                                                                           |
| `:core:preferences:api`    | Контракты `YaniAccountSettingsStore`, `YaniAuthPreferences`, `SavedYaniSessions`, `TokenStorageMode`                                                      | `commonMain`                                                                                                                                                         |
| `:core:preferences`        | Единые DataStore-хранилища (`SettingsDataStore`, `DataStoreSettingsStore`, `DataStoreAppearanceSettingsStore`, `DataStoreYaniAccountSettingsStore` и др.) | `androidMain`: AndroidKeyStore + Context DataStore; `desktopMain`: `OsKeychainSecretStore` + `DesktopYaniAuthPreferences` + `~/.yummytv/app_settings.preferences_pb` |
| `:core:storage:api`        | Контракты кэша и БД                                                                                                                                       | `commonMain`                                                                                                                                                         |
| `:core:storage`            | Room KMP (`AppDatabase`, DAO, `UserScopedCache`, `PendingMutationOutbox`, `PendingMutationQueue`)                                                         | `androidMain`: Android SQLite; `desktopMain`: `BundledSQLiteDriver` + `desktopStorageModule`                                                                         |
| `:core:paging`             | Общие утилиты пагинации                                                                                                                                   | `commonMain` / JVM                                                                                                                                                   |
| `:core:designsystem-theme` | Общая палитра (`AppTheme`, `YummySemanticColors`, Material 3 схемы)                                                                                       | Compose Multiplatform                                                                                                                                                |
| `:core:koin-compose`       | Интеграция Koin с Compose                                                                                                                                 | `commonMain`                                                                                                                                                         |

### Платформенные `core/*`

- **Desktop**: `:core:designsystem-desktop` (`DesktopScaffold`, `BaseDesktopScreen`,
  `DesktopPosterCard`, `DesktopIcons`, Compose Resources `Res.string.*` в
  `src/main/composeResources/values/strings.xml`).
- **Android**: `:core:designsystem`, `:core:network` (OkHttp + `buildYaniHttpClient` + DNS/SSL),
  `:core:error`, `:core:deeplink`, `:core:featuretoggle`, `:core:analytics`, `:core:tv`,
  `:core:utils`.

---

## 3. Структура фич (`:feature:*`) и матрица паритета

Типовая фича разделена на модули:

- `:feature:<name>:api` — публичные навигационные ключи и интерфейсы навигаторов (`IXxxNavigator`).
- `:feature:<name>:domain` — `.domain.model`, `.domain.repository`, `.domain.usecase` и Koin-модуль
  `di`.
- `:feature:<name>:data` — `.dto`, `.mapper`, `.network`, `.repository`, `.storage.mapper`,
  Koin-модули (`commonMain` + платформенные `androidMain`/`desktopMain`).
- `:feature:<name>:presentation` — `XxxState`, `XxxViewModel`, `.handler`, `.model`, `.mapper`,
  `.utils`, `di` (`featureXxxCommonPresentationModule` + Android `featureXxxPresentationModule`).
- `:feature:<name>:ui-mobile` / `ui-tv` / `ui-common-android` — экраны Android.
- `:feature:<name>:ui-desktop` — экраны Desktop (`XxxDesktopScreen.kt`, `.view/*`, `.utils/*`,
  `.model/*`).

### Матрица всех 25 фич

| Фича | Модули логики и контрактов | Android UI | Desktop UI и регистраторы |
|---|---|---|---|
| account | api, data, domain, presentation | ui-common-android, ui-mobile, ui-tv | IDesktopAccountEntry |
| bloggers | api, data, domain, presentation | ui-mobile, ui-tv | IDesktopBloggerVideosEntry |
| catalog | android, api, data, domain, presentation | ui-mobile, ui-tv | IDesktopCatalogEntry |
| collection | api, data, domain, presentation | ui-mobile, ui-tv | IDesktopCollectionEntry |
| comments | api, data, domain, presentation | ui-common-android, ui-mobile, ui-tv | IDesktopCommentsEntry |
| commonScreen | api, presenter | — | IImageViewEntry, IErrorScreenEntry (main) |
| community | api, presentation | ui-mobile | IDesktopCommunityEntry |
| details | api, data, domain, presentation | ui-mobile, ui-tv | IDesktopDetailsEntry |
| faq | api, presentation | ui-mobile | IDesktopFaqEntry |
| glossary | api, presentation | ui-mobile | IDesktopGlossaryEntry |
| home | api, data, domain, presentation | ui-mobile, ui-tv | IDesktopHomeEntry |
| library | api, data, domain, presentation | ui-mobile, ui-tv | IDesktopLibraryEntry |
| main | api, data, presentation | ui-mobile, ui-tv | DesktopScreen, DesktopNavigationHolder |
| messages | api, data, domain, presentation | ui-mobile | IDesktopMessagesEntry |
| pages | api, data, domain, presentation | ui-mobile | IDesktopSitePagesEntry |
| player | api, data, desktop-engine, domain, extractor, presentation | ui-common-android, ui-mobile, ui-tv | IDesktopPlayerEntry |
| playersetup | api, presentation | ui-mobile, ui-tv | — |
| posts | api, data, domain, presentation | ui-mobile, ui-tv | IDesktopPostsEntry |
| reviews | api, data, domain, presentation | ui-mobile, ui-tv | IDesktopReviewsEntry |
| schedule | api, data, domain, presentation | ui-mobile, ui-tv | IDesktopScheduleEntry |
| settings | api, data, domain, presentation | ui-common-android, ui-mobile, ui-tv | IDesktopSettingsEntry |
| update | api, data, domain, presentation | ui-common-android | IUpdateEntry |
| video-download | api, data, domain, presentation | ui-mobile | IDesktopVideoDownloadEntry |
| watch-later | api, data, domain, presentation | ui-mobile | IDesktopWatchLaterEntry |
| watching | domain | — | Сценарии продолжения просмотра без экрана |

В колонке Desktop указаны контракты регистрации. Реализации находятся в `ui-desktop` фич.
У `playersetup` собственный экран есть только на Android. В `video-download` общий
`DownloadQueueHandler` управляет командами очереди, а `VideoDownloadGroup` объединяет серии тайтла.
В `details` обе платформы используют фильтры серий, `EpisodeWatchedHandler` и `EpisodeDownloadHandler`.
Наличие общего модуля не гарантирует совпадения всех действий конкретного экрана.

---

## 4. Внедрение зависимостей (Koin)

- **Размещение модулей**: каждый слой регистрирует свой Koin-модуль в пакете `di` своей фичи
  (`featureXxxDomainModule`, `featureXxxDataModule`, `featureXxxCommonPresentationModule`,
  `featureXxxPresentationModule`, `desktopXxxDataModule`).
- **Android (`:app`)**:
    - `KoinGraphTask` (`build-logic`) генерирует `applicationModules()` с учётом подключённых в
      `settings.gradle.kts` опциональных `:source:*` и `:external:*`.
    - Старт Koin — в `YummyTvApplication.attachBaseContext`. Фоновые `CoroutineWorker` создаёт
      `AppWorkerFactory`.
    - Целостность графа без переопределений проверяет `ApplicationModulesTest`
      (`allowOverride(false)`).
- **Desktop (`:desktopApp`)**:
    - `desktopMainArchitectureModules(...)`
      ([DesktopCoreModule.kt](../desktopApp/src/main/kotlin/su/afk/yummy/tv/desktop/di/DesktopCoreModule.kt))
      собирает `desktopPreferencesModule`, `desktopStorageModule`, общие domain/data/presentation
      модули и `featureMainDesktopUiModule`. Задача `KoinGraphTask` генерирует `applicationModules()`
      из включённых флагами `yummytv.source.*` и `yummytv.external.*` проектов. Zetflix требует
      Android WebView и исключён из Desktop-графа.
    - Модули настроек, очереди загрузок и воспроизведения объявлены в своих фичах.
      `DesktopWindowViewModel` и `ClientSettingsViewModel` наблюдают один `ClientSettingsRepository.state`. Закрытие окна очищает
      ViewModel, а закрытие Koin освобождает менеджер загрузок и движок.
    - Целостность графа без переопределений проверяет `DesktopModulesTest` (`allowOverride(false)`).
- **Платформенные точки расширения без конфликтов Koin**:
    - Общие модули фич регистрируют репозитории и обработчики. Android и Desktop передают
      хранилища и платформенные зависимости. Оба приложения проверяют типы реализаций через
      [checkSharedGraph](../config/kmp-tests/su/afk/yummy/tv/testing/SharedGraph.kt).
    - Обязательные зависимости включают `DetailsResumeVideoResolver`, выбор продолжения просмотра,
      `INavigationManager`, `YaniRealtimeClient`, `PlayerStreamRepository` и на Desktop также `DesktopNavigationHolder`. Каждая платформа регистрирует
      `DetailsPlayback`,
      хранение вкладок и поддержку канала Android TV явно.
    - `DownloadQueueHandler` обрабатывает команды в `VideoDownloadViewModel` на Android
      и `DownloadQueueViewModel` на Desktop. `FindDownloadedEpisodeUseCase`
      сопоставляет тайтл, серию и озвучку. Старые загрузки Desktop без идентификатора тайтла
      доступны вручную.

---

## 5. Сеть, настройки, Keychain и офлайн-очередь

### Настройки и секреты (Keychain)

- **Единый файл настроек Desktop**: `~/.yummytv/app_settings.preferences_pb` (через
  `core:preferences` `createDesktopPreferencesDataStore`).
  Общий `ClientPreferencesRepository` хранит палитру и фон через `AppearanceSettingsStore`,
  язык через `YaniAccountSettingsStore`. Desktop переносит старый ключ темы при запуске.
  `ClientSettingsRepository` дополняет их настройками карточек, каталога загрузок и зеркала.
- **Хранение секретов Desktop**: `DesktopSecretStore` (`core:preferences` `desktopMain`):
    - `OsKeychainSecretStore`: macOS Keychain (`/usr/bin/security -i`, секреты передаются в Base64
      через stdin, не попадая в аргументы процесса), Linux `secret-tool`, при недоступности —
      автоматическое понижение до `FileDesktopSecretStore` (`~/.yummytv/.secrets`, права POSIX
      `0600`, `TokenStorageMode.FALLBACK`).
    - `DesktopYaniAuthPreferences` хранит `refreshToken` и `savedSessions` в `DesktopSecretStore`
      (переживают перезапуск).
    - `mirrorToken` и `applicationToken` хранятся только в `DesktopSecretStore` и никогда не
      записываются в `app_settings.preferences_pb`.

### HTTP-клиенты

В `:core:network:transport` общий слой задаёт контракты Yani, JSON, таймауты и политику зеркал.
`jvmMain` содержит фабрику HTTP-клиента, DNS, перехватчики OkHttp, отчёты о разрешении
потоков и WebSocket-клиент `DefaultYaniRealtimeClient`. Платформенные модули передают
поставщиков настроек, токенов и монитор доступности сети. Android использует `:core:network`,
а Desktop подключает `buildDesktopYaniHttpClient` и `DesktopConnectivity` из transport.

### Кэш и офлайн-мутации

- Room KMP (`AppDatabase`) + `UserScopedCache` работают на обеих платформах.
- `PendingMutationFlushRunner` из `:feature:main:data` обрабатывает очередь на обеих платформах.
  На Android его запускает WorkManager, на Desktop — планировщик в `IoApplicationScope`.
- Политика HTTP в `:core:network:transport` задаёт заголовки Yani и один повтор GET
  при временной ошибке. Проверка хоста выполняется до добавления заголовков.

---

## 6. Навигация и видеоисточники

Общий `AppNavHost` из `:core:navigation` подключает стек приложения и стеки вкладок к
`INavigationManager`. Для каждого стека Navigation3 сохраняет состояние Compose и
`ViewModelStore` его записей. Mobile, TV и Desktop передают собственные наборы регистраторов.

```mermaid
flowchart LR
    API["IDesktop*Entry"] --> DI["Koin и DesktopNavigationHolder"]
    DI --> HOST["AppNavHost"]
    HOST --> NAV["NavDisplay"]
    NAV --> CARD["Карточка тайтла"]
    NAV --> OVER["DialogWindowSceneStrategy"]
    OVER --> DIALOG["DialogWindow с комментариями"]
```

Метаданные `dialogWindow()` передают экран стратегии `DialogWindowSceneStrategy`.
Она сохраняет предыдущие записи как подложку `OverlayScene`. На Desktop выбор автора
заменяет комментарии профилем. Escape возвращает пользователя в карточку.

### Источники и плеер

`DefaultPlayerStreamRepository` и `ExtraSourceExtractor` в `:feature:player:data`
разрешают видео через общий контракт `PlayerStreamExtractor` без Android Context.
Чистые экстракторы используют JVM. Для источников с ресурсами и проверками устройства
общая логика находится в `jvmMain`, а DI платформы поставляет строки, каталоги кэша,
сведения о памяти и кодеках. Desktop размещает зеркало в `~/.yummytv/s3mirror`.
Воспроизведение на Desktop выполняет `PlaybackEngine` из `:feature:player:desktop-engine`
через `libvlc` со встроенным рендером кадров в Compose и локальным HTTP-прокси заголовков. На Android медиадвижок остаётся платформенным.

---

## 7. Проверки и соответствие `AGENTS.md`

Все KMP и Desktop-модули подчиняются правилам из корневого [AGENTS.md](../AGENTS.md):

- `.domain` разбит на `.domain.model`, `.domain.repository`, `.domain.usecase` (по одному публичному
  типу на файл, KDoc на use cases).
- `.data` разделяет `.dto`, `.mapper`, `.repository`, `.utils` (без inline-маппинга в репозиториях).
- Compose UI выносит дочерние компоненты в `.view` (по одному значимому компоненту на файл),
  хелперы/форматтеры — в `.utils`, UI-модели — в `.model`, `State`/`Event`/`Effect` — в
  `XxxState.kt`, пользовательские строки — в Compose Resources (`stringResource(Res.string.*)`).

Команды проверки из корня репозитория:

```bash
# Проверка структуры общих Repository / ViewModel
python3 scripts/check_shared_logic.py

# Сборка и тесты Desktop + общих KMP-модулей
./gradlew --no-daemon :desktopApp:assemble :desktopApp:test \
  :core:preferences:desktopTest :feature:settings:data:desktopTest \
  :feature:main:ui-desktop:test :feature:player:desktop-engine:desktopTest :feature:player:extractor:test

# Проверка Android-приложения и Koin-графа
./gradlew --no-daemon :app:testDebugUnitTest :feature:details:data:testAndroidHostTest \
  :feature:settings:presentation:testAndroidHostTest :app:assembleDebug

# Компиляция iOS-таргетов
./gradlew --no-daemon compileKotlinIosArm64 compileKotlinIosSimulatorArm64
```
