# Картинки и списки

Как приложение грузит картинки через Coil, как строятся ключи элементов списков и как устроена
пагинация. Только то, что есть в коде.

## Coil

Один `ImageLoader` на процесс, собирает `CoilImageLoaderInstaller` (`app/.../startup/`). Лоадер
создаётся лениво, на первой картинке: к этому моменту интерфейс уже выбран.

| Параметр                  | Значение                                                                                                                                   |
|---------------------------|--------------------------------------------------------------------------------------------------------------------------------------------|
| Memory cache              | `maxSizePercent`: `0.15` доступной памяти приложения, `0.10` при `isLowRamDevice`                                                          |
| Disk cache                | `cacheDir/image_cache`, фиксированные 100 МБ (не настраивается)                                                                            |
| Crossfade                 | Включён на мобильном интерфейсе, выключен на ТВ                                                                                            |
| Сеть                      | `KtorNetworkFetcherFactory` поверх `okHttpClient.newBuilder()` (общий пул соединений и диспетчер с API-клиентом, независимая конфигурация) |
| Дополнительные компоненты | `KodikThumbnailKeyer`, `KodikThumbnailFetcher.Factory`, `HistoryEpisodeThumbnailKeyer`, `HistoryEpisodeThumbnailFetcher.Factory`           |

Из комментариев в коде:

- Crossfade на ТВ выключен: анимация на каждой карточке грида стоит кадров на слабых приставках, а
  при DPAD-скролле её всё равно не видно.

### Ключ memory-кэша

`CachedAsyncImage` и `rememberCachedImageRequest(url)` задают `memoryCacheKey(url)` и
`placeholderMemoryCacheKey(url)`. По умолчанию Coil добавляет в ключ размер таргета, поэтому одна и
та же картинка в списке и на экране деталей имеет два ключа и грузится дважды. С общим ключом экран
деталей сразу показывает уже загруженное превью из списка как placeholder, пока подтягивается версия
в полном разрешении (KDoc `CachedAsyncImage`).

Картинки, которые рисует не `CachedAsyncImage`, берут запрос из `rememberCachedImageRequest`.

### Превью серий

`KodikThumbnail(iframeUrl)` с ключом кэша `kodik_thumb:<нормализованный iframe>` читается и пишется
не в общий дисковый кэш, а в собственный `DiskCache` (`KodikThumbnailCacheIO`,
`@KodikThumbnailDiskCache`). Код лежит в `core:utils` (пакет `kodik`), см.
[other-extractors.md](other-extractors.md).

### Версия постера

Выбора качества нет, `PosterQuality` удалён. Везде берётся версия `mega`: yani отдаёт в ней AVIF
(около 28 КБ,
570x800) тем, у кого в `Accept` есть `image/avif`, остальным подставляет полный JPEG
(`posters/full`, 784x1200).
Поэтому `mega` годится для любого устройства. WebP сознательно не используется: его версии мелкие
(до 250x350) и
на ТВ заметно портят качество.

- `Accept: image/avif` добавляется к запросам на `api.yani.tv` только если устройство декодирует
  AVIF (проба
  `ImageFormatProbe` выполняется один раз за процесс, `YaniRequestHeaderCache`). Без него yani
  подменяет все размеры
  постера одним JPEG, а зеркало `static.made.self` (есть только у AVIF `mega`) не включается.
- Для показа в UI: `AnimePoster.posterUrls()` (`mega` и, если это AVIF, копия на `static.made.self`)
  и `FallbackAsyncImage`.
  К копии переходим при 404/5xx и сетевом сбое yani.
- Для ссылки, которая пишется строкой (Room, модели вне Compose): `AnimePoster.defaultUrl()`, то
  есть тоже `mega`.

## Память

От `ActivityManager.isLowRamDevice` в коде зависят две вещи: доля memory cache Coil (`0.10` вместо
`0.15`) и `setForceHighestSupportedBitrate(!isLowRamDevice)` у трек-селектора плеера
(`PlayerExoPlayerFactory`). Буфер плеера определяется настройкой `PlayerBufferProfile`, а не типом
устройства ([player-buffering.md](player-buffering.md)). Других классификаций устройств по памяти
в коде нет.

## Пагинация

`pagingFlow` / `pagingSource` (`core/utils/.../paging/OffsetPagingSource.kt`):

- `PagingConfig(pageSize, initialLoadSize = pageSize, enablePlaceholders = false)`;
- `OffsetPagingSource` отдаёт `prevKey = null`, то есть догрузка вверх (PREPEND) невозможна;
- `itemKey` дедуплицирует элементы в пределах одного источника: повторы отбрасываются, серверные
  `nextOffset` и признак конца страницы сохраняются;
- пустая, но непоследняя страница (`items.isEmpty() && canLoadMore`) не завершает пагинацию:
  источник переходит на `nextOffset` и грузит дальше;
- `LoadResult.Page` строится без `itemsBefore` / `itemsAfter`;
- `getRefreshKey` сдвигает ключ на `initialLoadSize / 2` от якоря, не ниже `initialOffset`.

Параметр `maxSize` в `PagingConfig` нигде в проекте не задаётся.

## Ключи lazy-элементов

`lazyKey(prefix, id, index)` (`core/utils/.../lazylist/LazyKeys.kt`) возвращает `"$prefix:$id"`, а
для `id == null` (плейсхолдер пагинации) `"$prefix:placeholder:$index"`. KDoc функции:

- `Key "..." was already used` в Compose возникает, если в одном lazy-layout два элемента получили
  одинаковый ключ;
- сырой числовой id опасен: он может совпасть с id соседней секции того же `LazyColumn` и живёт в
  одном пространстве с индексами-плейсхолдерами (`items[index]?.id ?: index`);
- ключ обязан быть saveable-типом, поэтому `String`.

Правила, действующие в коде:

- `itemKey` передаётся в `pagingFlow` / `pagingSource` (`Pager` в `TopViewModel` тоже:
  `OffsetPagingSource(itemKey = { it.id })`).
- Дедупликация плоских списков делается не в UI, а в use case'ах, мапперах и источниках через
  `distinctBy` (например, `GetRecentlyAiredScheduleUseCase`, `CollectionStorageMapper`,
  `PostsMapper`).
- В `LibraryTvHistoryPage` ключ элемента берётся из `entries.historyFocusKeys()`, для плейсхолдера
  `lazyKey("history", null, index)`. KDoc `historyFocusKeys`: ключ намеренно без
  `watchedAtSeconds`, чтобы после просмотра серии, когда запись уезжает вверх, фокус ехал за ней;
  пара `animeId` + серия в истории не уникальна (пересмотр, разные озвучки), поэтому к повторам
  дописывается порядковый номер `#N`, иначе строки делили бы один `FocusRequester`. Этот же ключ
  использует `launchTvLazyListKeyFocusRestore` ([tv-focus.md](tv-focus.md)).

## Коллекции в состоянии

В `*State` применяются типы `kotlinx.collections.immutable`: `ImmutableList`, `ImmutableMap`,
`PersistentSet`, `PersistentMap` (например, `EpisodesState`). Зависимость подключает конвенционный
плагин `yummytv.android.library.compose` как `api`.

Где поле изменяется операторами `+` / `-` (`watchLaterEpisodes`, `resolvingDownloadKeys` в
`EpisodesState`), оно объявлено как `PersistentSet` / `PersistentMap`, а не `ImmutableSet` /
`ImmutableMap`: операторы `plus` / `minus` библиотеки определены на `Persistent*`. Файлы, которые их
используют, импортируют `kotlinx.collections.immutable.plus` / `minus` явно.
