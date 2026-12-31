# Хранилище и кэши

Что где лежит на устройстве, как читаются данные (offline-first, TTL) и что очищается при выходе,
обновлении и старте. Прогресс просмотра — [watch-progress.md](watch-progress.md), токены —
[network-and-auth.md](network-and-auth.md), кэши
плеера — [player-buffering.md](player-buffering.md),
загрузки — [video-download.md](video-download.md), картинки —
[image-loading-and-memory.md](image-loading-and-memory.md).

## Карта хранилищ

| Хранилище                        | Технология            | Что лежит                                                                                          | Модуль                   |
|----------------------------------|-----------------------|----------------------------------------------------------------------------------------------------|--------------------------|
| `yummy_cache.db` (`AppDatabase`) | Room, версия 54       | Кэши ответов API, прогресс просмотра, загрузки, «Позже», очередь мутаций, настройки Alloha-дорожек | `core:storage`           |
| `app_settings`                   | DataStore Preferences | Пользовательские настройки (внешний вид, плеер, язык, аккаунт)                                     | `core:preferences`       |
| `yani_auth_secure_preferences`   | SharedPreferences     | Зашифрованный refresh-токен и режим хранения                                                       | `core:preferences`       |
| `files/video_download_cache`     | Media3 `SimpleCache`  | Скачанные серии (без вытеснения)                                                                   | `feature:video-download` |
| Стриминговый кэш плеера          | Media3 `SimpleCache`  | `LeastRecentlyUsedCacheEvictor(50 МБ)`, `PlayerStreamingCacheProvider`                             | `feature:player`         |
| `cache/image_cache`              | Coil `DiskCache`      | Картинки, размер из настройки                                                                      | `app` (Coil)             |
| Кэш превью Kodik                 | Coil `DiskCache`      | Превью серий                                                                                       | `core:utils`             |
| Block Store                      | Google Play Services  | Копия refresh-токена для восстановления входа                                                      | `feature:account`        |

## Room

`StorageModule` собирает базу: `yummy_cache.db`, `addMigrations(*ALL_MIGRATIONS)` (цепочка от 7 к
текущей версии), `fallbackToDestructiveMigrationFrom(dropAllTables = true, 1..6)`. То есть версии
1–6 уничтожаются целиком, начиная с 7 миграции пишутся руками.

Схемы экспортируются (`exportSchema = true`, аргумент KSP `room.schemaLocation` в
`core/storage/build.gradle.kts`) в `core/storage/schemas/<AppDatabase>/<версия>.json` и коммитятся:
при каждом повышении версии БД новый JSON попадает в diff и по нему проверяется миграция. Схемы
версий до 54 не сохранились, экспорт начат с 54.

Сущности сгруппированы по доменам: библиотека, прогресс, аниме (детали, видео, рекомендации,
трейлеры), лента, топ, расписание, поиск, коллекции, аккаунт (профили, списки, оценки, подписки,
уведомления, статистика), комментарии, документы, загрузки, дорожки Alloha, «Позже», очередь
мутаций.

Миграции описаны в `core/storage/.../db/migrations/` и перечислены в `ALL_MIGRATIONS`.
`StorageCleanup.purgeStaleCaches` (`StorageCleanupStore`) удаляет кэши старше
7 суток (`CACHE_RETENTION_MS`) вместе с «осиротевшими» дочерними строками.

### Слои доступа

Для каждого домена свой набор: `Entity` + `Dao` + `XxxStorage` (интерфейс) + `XxxStore`
(реализация). Репозитории зависят от интерфейса `XxxStorage`, `Dao` наружу не торчит.

## Паттерны чтения

### offline-first по типизированной таблице

`offlineFirstCache(...)` (`core/storage/.../offlinefirst/OfflineFirstCache.kt`):

```
stored = forceRefresh ? null : read()
если stored есть и (isFresh(stored) или !isOnline()) → вернуть toDomain(stored)
  (isOnline по умолчанию `{ true }`: репозитории его не передают, так что ветка «офлайн» не работает и
  устаревший кэш отдаётся только после отказа сети. Передавать по `isOnline` монитора нельзя: флаг
  `VALIDATED` врёт при VPN и captive portal, и устаревшие данные перестали бы обновляться)
иначе fetchAndSave(); при ошибке сети вернуть устаревший кэш, если он есть, иначе onMissing(error)
```

- Каждый домен держит свою типизированную таблицу и свой `isFresh(ttlMs)`.
- Сетевая ошибка не показывается пользователю, если есть любой кэш: сначала устаревшие данные.
- Одновременные запросы не дедуплицируются (нет мьютекса по ключу): так же вели себя репозитории,
  которые этот хелпер заменил.
- `Domain` может быть nullable, поэтому «есть кэш с null» и «кэша нет» различаются явной проверкой.

### JSON-документ

`DocumentCacheStorage.getOrFetch(cacheKey, ttlMs, forceRefresh, decode, encode, fetch)`
(`DocumentCacheStore`): таблица `DocumentCacheEntry(cacheKey, payload, cachedAt)`.

- Запросы по одному ключу сериализованы `Mutex`'ом (`requestLocks`): параллельные вызовы ждут
  первого и берут его результат.
- Ошибка `fetch` при наличии декодируемого кэша отдаёт кэш, иначе пробрасывается.
- `invalidationVersion`: счётчик, увеличивается при `delete`, `deleteByPrefix`,
  `deleteUserNamespace`. Если за время `fetch` инвалидация произошла, результат не записывается:
  иначе запрос, начатый до выхода из аккаунта, сохранил бы чужие данные после чистки.

`UserScopedCache` строит ключ `user:$userId:$namespace:$language:$key` (гость — `user:0:…`) и (де)
сериализует значения через `DocumentCacheJson`. Выход пользователя чистит
`user:$userId:` по префиксу.

## TTL

Значения лежат рядом с репозиториями (`private const val ..._TTL_MS`).

| Данные                                              | TTL                  | Где                              |
|-----------------------------------------------------|----------------------|----------------------------------|
| Детали аниме                                        | 24 ч                 | `YaniAnimeRepository`            |
| Список видео (серии, озвучки)                       | Завершённый: 6 ч (авториз.) / 24 ч (гость); онгоинг: 30 мин / 6 ч | `YaniAnimeVideosRepository`      |
| Связанные, эпизоды (`episodeInfo`)                  | 24 ч / 7 суток       | `YaniAnimeRepository`            |
| Дополнительное публичное, персональные рекомендации | 6 ч / 5 мин          | `YaniAnimeRepository`            |
| Лента главной                                       | 1 мин                | `YaniHomeFeedRepository`         |
| Расписание                                          | 1 ч                  | `YaniScheduleRepository`         |
| Каталог: результаты / фильтры                       | 1 ч / 24 ч           | `YaniSearchRepository`           |
| Коллекции (детали, каталог)                         | 1 мин                | `YaniCollectionDetailRepository` |
| Комментарии                                         | 5 мин                | `YaniCommentsRepository`         |
| Посты (лента / деталь / категории)                  | 2 / 5 мин / 6 ч      | `YaniPostsRepository`            |
| Блогеры (лента / деталь / справочник)               | 2 / 5 мин / 6 ч      | `YaniBloggerVideosRepository`    |
| Аккаунт: короткий / средний / длинный               | 5 мин / 30 мин / 6 ч | `AccountStorageTtl.kt`           |
| Уведомления                                         | 2 мин                | `AccountStorageTtl.kt`           |
| Состояние списка аниме                              | 24 ч                 | `AccountStorageTtl.kt`           |
| Страницы сайта                                      | 24 ч                 | `YaniSitePagesRepository`        |
| Кэш резолва потока плеера                           | 3 мин                | `DefaultPlayerStreamRepository`  |

TTL — свежесть для чтения, а не срок удаления. Удаляет `StorageCleanup` по возрасту 7 суток.

## Очистка

| Когда                                          | Что чистится                                                                                                                              |
|------------------------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------|
| Холодный старт (`AppStartupMaintenanceRunner`) | `purgeStaleCaches`: кэши старше 7 суток и осиротевшие дочерние строки; `LegacyStreamingCachePruner`; старый `update.apk` при смене версии |
| Выход (`logout`)                               | Документ-кэш по `user:$id:`, user-scoped аккаунт, `expireAllVideos()` (`cachedAt = 0`), Block Store, токен, настройки аккаунта            |
| Смена пользователя при входе                   | Документ-кэш и user-scoped данные прошлого пользователя (до записи `setYaniAccount`)                                                      |
| Смена языка контента                           | Кэши ключуются по языку, чужой язык не читается                                                                                           |
| Удаление загрузки                              | Ресурсы по префиксам записи (`downloadResourcePrefixes`)                                                                                  |

`expireAllVideos()` не удаляет строки, а выполняет `UPDATE anime_video_caches SET cachedAt = 0`
(комментарий в `logout()`: в кэше видео лежат привязанные к пользователю `watched` и `subscribed`).
Таблица `watch_progress` в `logout()` не чистится.

### Изоляция по `ownerId` и перенос гостевых данных

Пользовательские таблицы (`library`, `watch_progress`, `continue_watching_suppressions`, `watch_later`)
разделены по колонке `ownerId` (`0` — гость, `userId` — авторизованный аккаунт). При входе в аккаунт
`MainViewModel` проверяет наличие гостевых записей (`GetGuestLibrarySummaryUseCase`) и, если для
этого `userId` предложение ещё не обрабатывалось (`isGuestLibraryTransferHandled`), показывает диалог
переноса (`TransferGuestLibraryToAccountUseCase`):

- **Библиотека (`library`)**: дополняет аккаунт отсутствующими списками, избранным (OR-слияние) и
  оценками с отправкой на сервер `api.yani.tv` (троттлинг `400 мс`, до 3 повторов по `Retry-After` /
  backoff при `429` и транзиентных сбоях), не перезаписывая существующие записи аккаунта. Каждый
  перенесённый тайтл сразу сохраняется локально, а флаг `isGuestLibraryTransferInProgress` позволяет
  автоматически продолжить оставшуюся дельту после убийства процесса.
- **Прогресс (`watch_progress`, `continue_watching_suppressions`) и «Отложенный просмотр» (`watch_later`)**:
  дополняются локально через `INSERT OR IGNORE` (`GuestLocalDataStore`).
- **Гостевая база (`ownerId = 0`)**: при переносе не изменяется и не очищается; при необходимости авторизованный пользователь может очистить её вручную через «Настройки → Хранилище → Очистить локальную библиотеку» (`GuestLocalDataStorage.clearGuestData()`).

## Очередь мутаций (outbox)

Мутации, которые не дошли до сервера из-за сети, не теряются: `PendingMutationOutbox` хранит их в
Room (`pending_mutations`: `id`, `type`, `payloadJson`, `createdAt`, `attemptCount`).

```
ViewModel/Handler  → повторяемый сбой → outbox.enqueue(type, payloadJson) → scheduleFlush()
PendingMutationSyncWorker (WorkManager, NetworkType.CONNECTED) → PendingMutationFlushRunner.flush()
  для каждой записи: apply(entry)
    успех                → remove(id)
    сетевая ошибка       → оставить, прогон возвращает retry (экспоненциальный backoff от 15 минут), попытки не тратятся
    4xx (кроме 401/408/425/429) → remove(id): повторять бессмысленно
    401 / 5xx / 408 / 425 / 429 / неразобранный ответ → recordAttemptFailure(id), оставить, retry;
                           после 8 попыток (MAX_ATTEMPTS) → remove(id)
  на первой повторяемой ошибке прогон останавливается (порядок записей сохраняется)
```

«Повторяемый сбой» (`isRetryableMutationFailure`, `core/model/.../error/NetworkErrors.kt`): любой
`IOException`, ответ 5xx/408/425/429 и `SerializationException` (HTML captive portal или страница
шлюза вместо JSON). Постоянные 4xx в очередь не попадают, мутация откатывается.

401 не считается отказом по сути мутации (проблема сессии), поэтому запись не стирается, а тратит
попытки. Очередь не привязана к пользователю и целиком чистится в `clearUserScoped` при выходе.

Когда очередь дожимается:

- сразу при появлении сети: `PendingMutationOnlineFlusher` на старте приложения и при каждом
  возврате
  `isOnline` ставит отдельную уникальную работу `pending_mutation_flush_on_online` (`KEEP`), которая
  не
  ждёт backoff уже ушедшего в retry прогона;
- перед синхронизацией библиотеки (`SyncRemoteLibraryUseCase`): иначе невыгруженное удаление
  (`remove_list`) вернулось бы с сервера подтяжкой и тайтл «воскрес» бы локально;
- перед выходом из аккаунта (`YaniAccountRepository.logout`, до 5 секунд): очередь чистится вместе с
  данными пользователя, а с токеном другого аккаунта слать нечем. Выход без сети теряет
  невыгруженное.

`PendingMutationFlusher` (`core/model/.../mutation`) — интерфейс для этих вызовов, реализация
`PendingMutationFlushRunner` в `:feature:main:data`; один `Mutex` разводит прогоны воркера и выхода
из аккаунта.

Типы (`PendingMutationTypes`, строки, чтобы БД переживала переименование enum'ов): `mark_watched`,
`remove_watched`, `set_list`, `remove_list`, `set_favorite`, `set_rating`, `delete_rating`,
`vote_review`.

- Общий раннер вызывает операции нескольких фич. В `:app` остаётся воркер WorkManager,
  Desktop запускает тот же раннер через свой планировщик.
- `schedule()` ещё взводит периодическую страховку (`PeriodicWork`, раз в 6 часов): мутация,
  поставленная в очередь, пока процесс убит, всё равно уйдёт.
- Типы объявлены в `PendingMutationTypes`, payload'ы (`encode`/`decode`) — в
  `PendingMutationPayloads.kt`, применяются в `PendingMutationFlushRunner.apply`. `mark_watched`
  хранит `videoId|time|duration|секунды`; записи старого формата из трёх полей читаются. Ветка
  `else -> Unit`
  для неизвестного типа завершается без ошибки, и запись удаляется как успешная.

## Настройки (DataStore)

Единый `preferencesDataStore("app_settings")` в `SettingsDataStore.kt` (делегат допускает ровно один
экземпляр на файл). Интерфейсы по областям в `core:preferences/.../settings/`:
`AppearanceSettingsStore`, `PlayerSettingsStore`, `CacheSettingsStore`, `YaniAccountSettingsStore`,
`SearchSettingsStore`, `EpisodePushSettingsStore`, `VideoExportSettingsStore`,
`AppLifecycleSettingsStore`, общий `SettingsStore`.

- Реализации (`DataStore*SettingsStore`) объявлены `internal` в `core:preferences`, наружу видны
  интерфейсы.
- Значения, нужные синхронно (порог «просмотрено», UA, снапшот размера кэша), зеркалятся в процесс
  на старте (`WatchedEpisodeRuleSync`, `DataStoreBrowserUserAgentProvider`) или читаются блокирующе
  с таймаутом там, где API платформы синхронное (`PlayerExoPlayerFactory`,
  `CoilImageLoaderInstaller`).
- Токен лежит не в DataStore, а в SharedPreferences (KDoc `YaniAuthPreferences`: токен должен
  оставаться зашифрованным на диске).

## Схемы

Чтение с offline-first (`offlineFirstCache`, `DocumentCacheStore.getOrFetch`):

```mermaid
sequenceDiagram
    participant VM as UseCase / Repository
    participant C as Кэш (Room)
    participant N as Сеть (Yani)
    VM->>C: прочитать запись
    alt свежая (cachedAt + TTL > now) и нет forceRefresh
        C-->>VM: данные
    else нет или устарела
        VM->>N: запрос
        alt успех
            N-->>VM: ответ
            VM->>C: записать (cachedAt = now)
            VM-->>VM: отдать свежее
        else ошибка
            VM->>C: взять устаревшее
            C-->>VM: данные (или ошибка, если кэша нет)
        end
    end
```

Слои кэша и сроки жизни:

```mermaid
flowchart LR
    subgraph Диск
        R[(Room v70<br/>кэш: TTL от 1 мин до 7 дн<br/>пользовательское: не чистится)]
        CD[(Coil disk<br/>размер из настроек)]
        MD[(Media3 SimpleCache<br/>только скачанные серии)]
    end
    subgraph Память
        CM[Coil memory<br/>% от RAM]
        RC[resolveCache ссылок плеера<br/>3 мин, до 8 записей]
        DNS[DNS BlockedHostDns<br/>5 мин / 1 мин при ошибке]
    end
    TEN[Tenrai флаги серий<br/>document_cache 7 дн, резерв 24 ч] --> R
```

Прочее: HTTP-кэша в Ktor нет (`expectSuccess = true`, один ретрай GET на 5xx и сетевые ошибки);
кэша стриминга Media3 при обычном просмотре нет. Версия в имени namespace (`-v4`, `-v5`) — ручная
инвалидация при смене формата. Параметр `isOnline` в `offlineFirstCache` по умолчанию `true` и не
передаётся намеренно (см. [offline.md](offline.md)).
