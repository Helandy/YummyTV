# Документация

Технические заметки по внутреннему устройству приложения. Описывают механику приложения в некоторых
важных местах.

## Архитектура и UI

- [architecture.md](architecture.md) — карта модулей, слои фичи, правила зависимостей, как экран
  попадает в навигацию. Точка входа в остальные доки.
- [kmp-structure.md](kmp-structure.md) — структура KMP: таргеты, source sets, матрица 25 фич Android
  vs
  Desktop, граф Koin, единые настройки `core:preferences`, Keychain и сеть.
- [navigation.md](navigation.md) — Navigation3: два уровня back stack, сцены, как добавить экран,
  диплинки.
- [deeplinks.md](deeplinks.md) — таблица всех диплинков: схема `yummytv://`, ссылки сайта, поиск,
  локальное видео, кто их порождает.
- [mvi-presentation.md](mvi-presentation.md) — `State` / `Event` / `Effect`, `BaseViewModel`,
  handler'ы, одноразовые события, связь с Compose.
- [mobile-tv-ui-sharing.md](mobile-tv-ui-sharing.md) — один APK для двух интерфейсов: коллизии
  файлов и строк, общая тема, `CompositionLocal`.
- [tv-focus.md](tv-focus.md) — фокус и скролл на ТВ: гриды, возврат фокуса, потеря фокуса в меню.
- [insets-and-sheets.md](insets-and-sheets.md) — нижние инсеты, `BaseScreen`, высота и отступы
  шторок.
- [image-loading-and-memory.md](image-loading-and-memory.md) — Coil, качество постеров, Paging,
  ключи
  lazy-списков, коллекции в состоянии.

## Данные и API

- [yani-api.md](yani-api.md) — контракт и странности API yani: серии, прогресс, профиль, сезоны,
  расписание.
- [network-and-auth.md](network-and-auth.md) — HTTP-клиенты, токен и режимы хранения, ошибки,
  `network_security_config`.
- [token.md](token.md) — токен приложения (`X-Application`): публичный токен до входа, автосоздание
  и переиспользование после авторизации, настройка `local.properties`.
- [own-backend.md](own-backend.md) — свой сервер вместо моего: API не прокси; контракт ручек TMDB
  (серии),
  `availability` (озвучки) и static (постеры), настройка в `local.properties`.
- [storage-and-cache.md](storage-and-cache.md) — Room, DataStore, offline-first и TTL, очистка,
  очередь мутаций.
- [api-cache.md](api-cache.md) — сводная таблица GET-ручек API: время кэша (TTL), возможность
  принудительного обновления и состав данных.
- [watch-progress.md](watch-progress.md) — путь прогресса просмотра: локальная запись, отправка на
  сервер, Watch Next, запуск с другого устройства.
- [new-episodes.md](new-episodes.md) — «новые серии из ваших списков»: формула, блок на главной,
  пуши.

## Плеер

- [player-architecture.md](player-architecture.md) — ViewModel, поведения источников, сервис
  медиа-сессии, подключение UI, различия ТВ и мобилки.
- [player-scenarios.md](player-scenarios.md) — сценарии кнопки «Следующая серия», конца серии,
  выбора озвучки, финальной оценки/подписок и скачанных серий.
- [other-extractors.md](other-extractors.md) — как iframe-URL превращается в поток: общая схема и
  Kodik, VK, Rutube, Sibnet, Aksor, Zedfilm, YummyPlayer.
- [yummyplayer.md](yummyplayer.md) — YummyPlayer (`yummyplayer.me`): `yp-token`, MPEG-DASH,
  BMP-обёртка, AES-128-CTR, loopback-прокси и фильтрация озвучки.
- [alloha-player.md](alloha-player.md) — Alloha: сессия по HTTP (Borth + bnsi), loopback-прокси,
  ротация, лестница отказа. Открывать при любой правке `source/alloha/data`.
- [alloha-session-investigation.md](alloha-session-investigation.md) — Alloha: журнал расследования
  блока
  `session_blocked` (что пробовали, из каких репозиториев, что помогло)
- [cvh-player.md](cvh-player.md) — CVH: подписанные ссылки okcdn, переезд на резервный узел,
  User-Agent, Cast.
- [player-buffering.md](player-buffering.md) — буфер `DefaultLoadControl`, различия Kodik, CVH и
  Alloha, диагностика остановок.
- [task/all-players-synthetic-master.md](task/all-players-synthetic-master.md) — выбор качества и
  восстановление при зависании.
- [video-download.md](video-download.md) — офлайн-загрузки: воркер, стратегии, ключи кэша, экспорт.
- [offline.md](offline.md) — поведение без сети и при нестабильной связи: что работает, что нет, как
  проверять.
- [continue-watching.md](continue-watching.md) — правила карточек «Продолжить просмотр».

## Аккаунт

- [local-auth-session-transfer.md](local-auth-session-transfer.md) — вход на ТВ через телефон по
  локальной сети: NSD, QR, протокол, шифрование.
- [block-store-session-restore.md](block-store-session-restore.md) — восстановление входа после
  переустановки через Block Store.
- [password-manager-autofill.md](password-manager-autofill.md) — сохранение пароля в менеджере
  паролей.
- [passkey-auth.md](passkey-auth.md) — вход и создание ключей доступа (Passkey / WebAuthn) через
  Credential Manager, особенности контракта yani и `assetlinks.json`.
- [subscriptions.md](subscriptions.md) — подписки на озвучку: контракт yani API, ключи, два экрана.
- [anime-list-transfer.md](anime-list-transfer.md) — импорт и экспорт списка аниме (Shikimori /
  MyAnimeList): форматы XML и JSON, пакетный поиск ID, троттлинг мутаций.

## Сборка, выпуск и окружение

- [android-install.md](android-install.md) — инструкция по установке `YummyTV-*.apk` на Android и Android TV (включая LocalSend).
- [ios-install.md](ios-install.md) — инструкция по установке `YummyTV-*.ipa` на iPhone/iPad (SideStore, Sideloadly, AltStore, TrollStore).
- [release-and-ci.md](release-and-ci.md) — типы сборки, CI, выпуск на GitHub, самообновление.
- [desktop-build.md](desktop-build.md) — запуск и сборка Desktop-версии (`:desktopApp`), настройка `libvlc`, упаковка `.dmg`/`.exe`/`.msi`/`.deb`/`.rpm`.
- [ios-build.md](ios-build.md) — сборка iOS-версии (`iosApp` + `iosShared`), выпуск unsigned `.ipa`, запуск на iPhone и симуляторе.
- [beta-updates.md](beta-updates.md) — бета-канал: нумерация версий, публикация, выбор релиза.
- [varioqub-config.md](varioqub-config.md) — все ключи удалённого конфига Varioqub и когда они
  применяются.
- [baseline-profile.md](baseline-profile.md) — генерация и проверка baseline profile, бенчмарки.
- [startup-metrics.md](startup-metrics.md) — замер холодного старта у пользователей.
- [analytics-and-logging.md](analytics-and-logging.md) — события, ошибки, файл логов, что нельзя
  отправлять.
- [tv-device-quirks.md](tv-device-quirks.md) — где код зависит от типа устройства: ТВ, Cast, режим
  хранения токена, память, loopback.

## Разработка

- [git-hooks-and-code-style.md](git-hooks-and-code-style.md) — хуки, формат коммитов, ktlint, lint.
- [unit.md](unit.md) — как оформлять unit-тесты.
- [ui-tests.md](ui-tests.md) — как оформлять инструментальные UI-тесты Compose (androidTest).
