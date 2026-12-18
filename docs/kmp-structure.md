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
| **Android Mobile & TV**                   | `:app` (`YummyTvApplication`, `MobileActivity`, `TvActivity`) | `:app:assembleDebug`                                      | `:feature:*:ui-mobile`, `:feature:*:ui-tv`, `:feature:*:ui-common`                |
| **JVM Desktop (macOS / Linux / Windows)** | `:desktopApp` (`su.afk.yummy.tv.desktop.MainKt`)              | `:desktopApp:run`, `:desktopApp:packageDmg`               | `:feature:main:ui-desktop`, `:feature:*:ui-desktop`, `:core:designsystem-desktop` |
| **iOS (библиотечный слой)**               | KMP-таргеты `iosArm64`, `iosSimulatorArm64`                   | `compileKotlinIosArm64`, `compileKotlinIosSimulatorArm64` | Отдельного `iosApp` пока нет                                                      |

В модулях домена `yummytv.kmp.domain` задаёт единый JVM-таргет для Android и Desktop
и две цели iOS. Платформенные UI-модули используют обычный `src/main`.

Модули с раздельными целями Android и Desktop подключают convention-плагин `yummytv.kmp.library`
(`build-logic/.../KmpLibraryPlugin.kt`), который настраивает source sets:

- `commonMain` / `commonTest` — платформонезависимые модели, контракты, репозитории, use cases,
  ViewModel/Handler, Koin-модули.
- `jvmMain` / `jvmTest` — код, общий для Android и Desktop (JVM-утилиты `java.net`, `Calendar`,
  `MessageDigest` и др.).
- `androidMain` / `androidHostTest` — Android-специфичные фабрики, Room/DataStore-провайдеры,
  WorkManager, системные службы, Navigation3-регистрации.
- `desktopMain` / `desktopTest` — Desktop-реализации (OS Keychain, DataStore в `~/.yummytv`, Room
  `BundledSQLiteDriver`, libmpv/VLC).
- `iosMain` — минимальные адаптеры для компиляции iOS-таргетов.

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
- `:feature:<name>:ui-mobile` / `ui-tv` / `ui-common` — экраны Android.
- `:feature:<name>:ui-desktop` — экраны Desktop (`XxxDesktopScreen.kt`, `.view/*`, `.utils/*`,
  `.model/*`).

### Матрица всех 25 фич

| Фича                       | Domain / Data / Presentation в KMP                                                                           | Android Mobile / TV                            | Desktop UI                                                                                                                            | Статус на Desktop                                                                                                                                 |
|----------------------------|--------------------------------------------------------------------------------------------------------------|------------------------------------------------|---------------------------------------------------------------------------------------------------------------------------------------|---------------------------------------------------------------------------------------------------------------------------------------------------|
| `main`                     | `data`, `presentation` в KMP                                                                                 | `ui-mobile`, `ui-tv`                           | `:feature:main:ui-desktop` (`DesktopScreen`, `DesktopWindowViewModel`, `Sidebar`, `DesktopAppController`, `DesktopNavigationManager`) | Базовый каркас + Главная                                                                                                                          |
| `home`                     | `domain`, `data`, `presentation` в KMP                                                                       | `ui-mobile`, `ui-tv`                           | `HomeDesktopScreen` (в `:feature:home:ui-desktop`), общая `HomeViewModel`                                                             | Перенесена (без подборок/видео в ленте и `HomeRecommendations`)                                                                                   |
| `catalog`                  | `domain`, `data`, `presentation` в KMP                                                                       | `ui-mobile`, `ui-tv`, `android`                | `:feature:catalog:ui-desktop` (`CatalogSearchDesktopScreen`, `CatalogFilterPanel`), общая `CatalogViewModel`                          | Поиск, сортировка + направление, панель фильтров (типы/жанры), история поиска, случайное аниме                                                    |
| `details`                  | `domain`, `data`, `presentation` в KMP                                                                       | `ui-mobile` (13 экранов), `ui-tv` (14 экранов) | `:feature:details:ui-desktop` (`DetailsDesktopScreen`, `DetailsLibraryBar`), общая `DetailsViewModel`                                 | Основная карточка, библиотека, избранное, комментарии/отзывы, список серий Yani; 11 подэкранов и `:source:*:data` пока не подключены              |
| `library`                  | `domain`, `data`, `presentation` в KMP                                                                       | `ui-mobile`, `ui-tv`                           | `:feature:library:ui-desktop` (`LibraryDesktopScreen`), общая `LibraryViewModel`                                                      | Все вкладки + история, сортировка и направление; без `ListTransfer`                                                                               |
| `schedule`                 | `domain`, `data`, `presentation` в KMP                                                                       | `ui-mobile`, `ui-tv`                           | `:feature:schedule:ui-desktop` (`ScheduleDesktopScreen`), общая `ScheduleViewModel`                                                   | Список, фильтр «Только в библиотеке», обновление, выбор дней                                                                                      |
| `account`                  | `domain`, `data`, `presentation` в KMP                                                                       | `ui-mobile` (11 экранов), `ui-tv` (3 экрана)   | `:feature:account:ui-desktop` (`AccountDesktopScreen`, `AccountStatsCard`), общая `AccountViewModel`                                  | Вход/выход (токены в Keychain), профиль, статистика; 10 подэкранов (друзья, уведомления, редактирование, регистрация и др.) пока не вынесены в UI |
| `comments`                 | `domain`, `data`, `presentation` в KMP                                                                       | `ui-mobile`, `ui-tv`, `ui-common`              | `CommentsDesktopScreen` (в `:feature:community:ui-desktop`), общая `CommentsViewModel`                                                | Модальное окно из карточки: список, сортировка, ответы, лайки/дизлайки, редактирование, удаление с подтверждением                                 |
| `reviews`                  | `domain`, `data`, `presentation` в KMP                                                                       | `ui-mobile`, `ui-tv`                           | `ReviewsDesktopScreen` (в `:feature:community:ui-desktop`), общая `ReviewsListViewModel`                                              | Модальное окно из карточки: чтение, сортировка, голосование; без детального экрана и создания отзывов                                             |
| `player`                   | `domain`, `api` в KMP; `data`/`extractor`/`presentation` Android; `:feature:player:desktop-engine` (Desktop) | `ui-mobile`, `ui-tv`, `ui-common`              | `:feature:player:ui-desktop` (`PlayerDesktopScreen`) + `PlaybackViewModel` (libmpv/VLC)                                               | Отдельный Desktop-движок в отдельном окне; без iframe-экстракторов и плейлиста серий                                                              |
| `settings`                 | `api`, `domain`, `data`, `presentation` в KMP                                                                | `ui-mobile` (5 экранов), `ui-tv`, `ui-common`  | `:feature:settings:ui-desktop` (`SettingsDesktopScreen`) + `ClientSettingsViewModel` поверх `core:preferences` + Keychain             | Основные настройки + единое хранилище с `core:preferences`; без 11 Android-категорий                                                              |
| `video-download`           | `domain`, `data`, `presentation` в KMP                                                                       | `ui-mobile`                                    | `:feature:video-download:ui-desktop` (`DownloadsDesktopScreen`) + `DownloadQueueViewModel`                                            | Плоская очередь MP4/HLS (ffmpeg); без группировки по тайтлам                                                                                      |
| `collection`               | `api`, `domain`, `data`, `presentation` в KMP                                                                | `ui-mobile`, `ui-tv`                           | —                                                                                                                                     | Отсутствует на Desktop (`NoOp`)                                                                                                                   |
| `posts`                    | `api`, `domain`, `data`, `presentation` в KMP                                                                | `ui-mobile`, `ui-tv`                           | —                                                                                                                                     | Отсутствует на Desktop (`NoOp`)                                                                                                                   |
| `community` (хаб)          | `api`, `presentation` в KMP                                                                                  | `ui-mobile`                                    | —                                                                                                                                     | Отсутствует на Desktop (модуль `community:ui-desktop` содержит только комментарии и отзывы)                                                       |
| `bloggers`                 | `api`, `domain`, `data`, `presentation` в KMP                                                                | `ui-mobile`, `ui-tv`                           | —                                                                                                                                     | Отсутствует на Desktop (`NoOp`)                                                                                                                   |
| `messages`                 | `api`, `domain`, `data`, `presentation` в KMP                                                                | `ui-mobile`                                    | —                                                                                                                                     | Отсутствует на Desktop                                                                                                                            |
| `playersetup`              | `api` в KMP; `presentation` Android                                                                          | `ui-mobile`, `ui-tv`                           | —                                                                                                                                     | Отсутствует на Desktop                                                                                                                            |
| `faq`, `glossary`, `pages` | `api`, `presentation` (`pages`: +`domain`/`data`) в KMP                                                      | `ui-mobile`                                    | —                                                                                                                                     | Отсутствуют на Desktop (`NoOp`)                                                                                                                   |
| `watch-later`              | `api`, `domain`, `data`, `presentation` в KMP                                                                | `ui-mobile`                                    | —                                                                                                                                     | Отсутствует на Desktop                                                                                                                            |
| `update`                   | `api`, `data`, `presentation` в KMP                                                                          | `ui`                                           | —                                                                                                                                     | Отсутствует на Desktop                                                                                                                            |
| `commonScreen`             | `api`, `presenter` в KMP                                                                                     | `presenter` (`ErrorScreen`, `ImageViewScreen`) | —                                                                                                                                     | Отсутствует на Desktop (`NoOp`)                                                                                                                   |
| `watching`                 | `domain`                                                                                                     | Используется в `home`/`library`                | —                                                                                                                                     | Только доменный модуль                                                                                                                            |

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
      модули и `desktopNavigationModule()`.
    - Модули настроек, очереди загрузок и воспроизведения объявлены в своих фичах.
      `DesktopWindowViewModel` получает контракты настроек и очереди. Закрытие окна очищает
      ViewModel, а закрытие Koin освобождает менеджер загрузок и движок.
    - Целостность графа без переопределений проверяет `DesktopModulesTest` (`allowOverride(false)`).
- **Платформенные точки расширения без конфликтов Koin**:
    - Общие модули фич регистрируют репозитории и обработчики. Android и Desktop передают
      хранилища и платформенные зависимости. Оба приложения проверяют типы реализаций через
      [checkSharedGraph](../config/kmp-tests/su/afk/yummy/tv/testing/SharedGraph.kt).
    - Обязательные зависимости включают `DetailsResumeVideoResolver`, выбор продолжения просмотра,
      прогресс, расчёт расписания и версию приложения. Каждая платформа регистрирует
      `DetailsPlayback`,
      хранение вкладок и поддержку канала Android TV явно.
    - `DownloadQueueViewModel` управляет действиями очереди. Android подключает её к
      `VideoDownloadViewModel`, Desktop использует напрямую. `FindDownloadedEpisodeUseCase`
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

- **Android**: `buildYaniHttpClient` (OkHttp, `expectSuccess = true`, `HttpRequestRetry` для GET,
  `Authorization: Bearer`, `X-Application`, `Lang`, `Accept` для картинок, `YaniContactTracker`,
  маскирующее логирование).
- **Desktop**:
    - `buildDesktopYaniHttpClient`
      ([DesktopYaniHttpClient.kt](../desktopApp/src/main/kotlin/su/afk/yummy/tv/desktop/network/DesktopYaniHttpClient.kt))
      для `YaniClientProvider`: `expectSuccess = true`, `HttpRequestRetry` для GET, автоматическая
      подстановка `Authorization: Bearer`, `X-Application` и `Lang` для `api.yani.tv`.
    - Отдельный `platformClient()` (`expectSuccess = false`) для `DreamerscastResolver`, который
      вручную проверяет HTTP-статусы.

### Кэш и офлайн-мутации

- Room KMP (`AppDatabase`) + `UserScopedCache` работают на обеих платформах.
- `PendingMutationFlushRunner` из `:feature:main:data` обрабатывает очередь на обеих платформах.
  На Android его запускает WorkManager, на Desktop — планировщик в `IoApplicationScope`.
- Политика HTTP в `:core:network:transport` задаёт заголовки Yani и один повтор GET
  при временной ошибке. Проверка хоста выполняется до добавления заголовков.

---

## 6. Навигация и видеоисточники

- **Android**: Navigation3 (`AppNavHost`), два уровня back stack, `MobileNavigationHolder` (24
  регистратора) и `TvNavigationHolder` (17 регистраторов).
- **Desktop**: `DesktopAppController` (боковая панель `Section`, стек `detailsStack` с дедупликацией
  верхнего `animeId`, модальные окна комментариев и отзывов) + `DesktopNavigationManager`
  (`INavigationManager` → `DesktopNavKey`).
- **Видеоисточники**: на Desktop подключён только KMP-парсер `:source:dreamerscast:parser` и
  нативный движок `:feature:player:desktop-engine` (libmpv/VLC). Остальные `:source:*:data` и
  `:feature:player:extractor` пока подключены только в `:app`.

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
  :core:preferences:desktopTest :feature:settings:data:desktopTest

# Проверка Android-приложения и Koin-графа
./gradlew --no-daemon :app:testDebugUnitTest :feature:details:data:testAndroidHostTest

# Компиляция iOS-таргетов
./gradlew --no-daemon compileKotlinIosArm64 compileKotlinIosSimulatorArm64
```
