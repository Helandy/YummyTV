# Сеть, токен и ошибки

Как приложение ходит в сеть, где лежит токен и что происходит при отказе Keystore. Контракт самого
API — [yani-api.md](yani-api.md). Вход через
телефон — [local-auth-session-transfer.md](local-auth-session-transfer.md), вход по Passkey —
[passkey-auth.md](passkey-auth.md), восстановление после
переустановки — [block-store-session-restore.md](block-store-session-restore.md).

## Клиенты

Все клиенты создаются в `core/network/` и строятся от одного базового `OkHttpClient` (`NetworkModule.provideOkHttpClient`).
Он источник пула соединений, диспетчера и DNS (DoH для картинок TMDB и yani (любой поддомен `yani.tv`, кроме `api.yani.tv`: хост картинок уже менялся) при блокировке или сбое DNS, короткие таймауты и память о сбое для хостов
картинок). Таймауты и память о сбое касаются только запросов картинок (путь с расширением `jpg/jpeg/png/webp/avif/gif`), а не любых
запросов к поддоменам yani (`alloha.yani.tv` отдаёт страницу плеера). Память о сбое (`HostFailureMemoryInterceptor`): две неудачи подряд
(таймаут, отказ соединения, сбой TLS) помечают хост упавшим на минуту, запросы к нему сразу падают, и цепочка источников постера
идёт дальше; потом пропускается один пробный запрос. Обрыв соединения и отмена хост не помечают. Остальные берут его через `newBuilder()` или `engine { preconfigured = okHttpClient }`. Все таймауты лежат в
одном объекте `NetworkTimeouts` (`core/network/NetworkTimeouts.kt`), Ktor-клиенты собирает `okHttpKtorClient`
(`HttpClientFactory.kt`): общий каркас (движок, `HttpTimeout`, `ContentEncoding`), профиль добавляет своё.

OkHttp (`newBuilder()` от базового, свой `Dispatcher`):

| Квалификатор       | Профиль таймаутов (connect / read) | Кто использует                                                  |
|--------------------|------------------------------------|------------------------------------------------------------------|
| `@StreamingOkHttp` | `Streaming` 16 с / 16 с            | `PlayerDataSourceFactory`: сегменты и плейлисты при воспроизведении |
| `@DownloadOkHttp`  | `Download` 30 с / 30 с             | `VideoDownloadExecutor`: загрузки серий всех источников          |
| `@AllohaOkHttp`    | `Alloha` 10 с / 15 с               | `AllohaExtractor`: страница плеера, `bnsi`, отчёты, WebSocket     |

Ktor:

| Клиент                          | Где                          | Таймауты (connect / request)                       | Назначение                                                           |
|---------------------------------|------------------------------|----------------------------------------------------|----------------------------------------------------------------------|
| Yani (`YaniHttpClientProvider`) | `buildYaniHttpClient`        | `Yani` 10 с / 20 с (+ socket 15 с), ретрай GET     | API yani: заголовки сессии, `YaniApiJson`, `expectSuccess`            |
| `@PlayerResolveClient`          | `NetworkModule`              | `Api` 10 с / 15 с; `KtorPlayerHttpClient`: GET 10 / 15 с (`ResolveGet`), POST 8 / 10 с (`ResolvePost`) | Экстракторы: HTML, m3u8, без JSON и без токена; `ContentEncoding` нагружен (Zedfilm без gzip отвечает 404) |
| `@UnauthenticatedJsonClient`    | `NetworkModule`              | `Api` 10 с / 15 с                                  | Публичные сторонние API (GitHub, MAL): `ContentNegotiation`, без токена |
| `@KodikHttpClient`              | `NetworkModule`              | без значений по умолчанию, запросы задают сами     | Превью серий Kodik                                                   |
| Coil                            | `CoilImageLoaderInstaller`   | без таймаутов и gzip Ktor                          | Картинки, [image-loading-and-memory.md](image-loading-and-memory.md)  |

### User-Agent

Где какой UA и почему. Имя заголовка одно: `HttpHeaderNames.USER_AGENT`, хелперы `userAgentOrNull()` и
`withUserAgentIfAbsent()` лежат в `core/utils/network/HttpHeaderUtils.kt`. Браузерный UA-литерал (`Mozilla/5.0`) и
строка `"User-Agent"` вне перечисленных ниже мест ломают `HttpClientGuardTest`.

| Кому | UA | Где задаётся |
|---|---|---|
| Балансеры и их CDN (CVH, Kodik, VK, Rutube, Sibnet, Aksor, Zedfilm, превью Kodik, AniDub, Sameband) и загрузки (если экстрактор UA не передал) | профиль из настроек: Windows Chrome 149 (по умолчанию), Linux Chrome 149, Android Chrome 125 Mobile; закрытый список, okcdn отвечает 400 на любой другой (macOS, Safari, Firefox, okhttp, пустой) | `BrowserUserAgentProfile` (`core/model`), выбор в Настройки → Плеер, отдаёт `BrowserUserAgentProvider`, подробности в [cvh-player.md](cvh-player.md) §4 |
| Alloha (страница, `bnsi`, WebSocket, `/events`, `/stat`, сегменты) | UA системного WebView (`WebSettings.getDefaultUserAgent`), запасной Firefox 159 Linux; client hints выводятся из него | `AllohaExtractor.sessionUserAgent`, привязан к fingerprint ([alloha-player.md](alloha-player.md)) |
| Moon (страница и поток) | Linux Chrome 124 + набор client hints страницы плеера Mikai | `MoonApi.USER_AGENT`, меняется только целиком |
| Yani API, `@UnauthenticatedJsonClient` (GitHub, MAL, JSON-источники), Coil | не задан: дефолт OkHttp (`okhttp/<версия>`) | нигде; на проводе не проверялось. Для CVH такой UA недопустим, остальным подходит |
| WebView (трейлеры, hCaptcha), Chromecast, AppMetrica/Varioqub | свой UA сторонней библиотеки | вне нашего контроля |

Торренты: `@TorrentHttpClient` (Ktor на общем OkHttp, JSON, профиль `Api`) ходит в индексатор (JacRed/Jackett) и
в TorrServer; сам поток с TorrServer играет обычный Media3 через `@StreamingOkHttp`.

### Исключения (вне `core/network`)

| Что                                                  | Где                                        | Почему                                                              |
|------------------------------------------------------|--------------------------------------------|---------------------------------------------------------------------|
| `@LocalAuthHttpClient` на Ktor CIO, профиль `Lan` 5 с / 10 с | `AccountDataModule` (feature/account) | OkHttp не пускает cleartext на `192.168.x.x`, CIO работает на сырых сокетах |
| OkHttp для DoH                                       | `ImageHostsDns` (`core/network`)          | иначе рекурсия DNS: резолвер сам не может резолвиться через себя     |
| `Socket().connect` — TCP-проба                       | `AndroidNetworkConnectivityMonitor` (`core/network`) | проверка доступности без HTTP                                  |
| WebView (`TrailerWebPlayer`, hCaptcha)               | `core/designsystem`, `feature/account`     | свой сетевой стек браузера, мы его не контролируем                   |
| AppMetrica, Varioqub                                 | SDK                                        | собственная сеть, не наша                                            |

`URL(...)` в экстракторах и `AllohaMirrorPicker` только разбирают адреса и в сеть не ходят.

**Правило:** новый клиент создаётся только в `core/network` и берётся через DI. `OkHttpClient.Builder()`,
`HttpClient(...)` (Ktor), `HttpURLConnection`, `DefaultHttpDataSource` вне `core/network` ломают
`HttpClientGuardTest` (`core/network/src/test/.../guard`). Законное исключение добавляется в `ALLOWED` теста с причиной и
в таблицу выше.

Нельзя:

- Вешать `ContentNegotiation` на общий клиент. Он ходит в плееры и за m3u8/HTML, и навязанный
  `Accept: application/json` менял бы ответы этих запросов. Поэтому JSON-клиент отдельный.
- Использовать клиент yani для сторонних API: он добавляет токены и ходит только в
  `api.yani.tv` (плагин `YaniApplicationHeader` проверяет хост).
- Отправлять в `@LocalAuthHttpClient` внешний URL: он на CIO и обходит `network_security_config`, а
  проверка TLS-политики к такому запросу не применится.

### Клиент yani

`YaniHttpClientProvider.get()` строит клиент лениво и один раз (mutex + `Dispatchers.IO`).
`YaniRequestHeaderCache` держит `applicationToken` и `refreshToken` в `@Volatile` полях, обновляемых
подпиской на потоки хранилищ (`collectLatest`). Язык `Lang` читается из хранилища на каждый запрос:
кэшированное поле отставало бы после смены языка, и первый запрос уходил бы со старым заголовком.

Заголовки на `api.yani.tv`:

| Заголовок       | Значение                                                    |
|-----------------|-------------------------------------------------------------|
| `X-Application` | Токен приложения                                            |
| `Lang`          | Код языка контента (`yaniContentLanguage.apiCode`)          |
| `Authorization` | `Bearer <refresh-токен>`, если вызов сам не задал заголовок |

Если вызов задаёт `Authorization` явно (проверка токена при входе: `getProfile(token)`), заголовок
из кэша его не перетирает.

Ретраи: два повтора, пауза 500 мс × номер, только GET на 5xx и исключения (кроме отмены). Мутации не
ретраятся: они могут быть неидемпотентны.

### Логирование

В debug Ktor `Logging` с `LogLevel.BODY`, тег logcat — `Ktor Client` (с пробелом). Два слоя защиты:

- `sanitizeHeader` маскирует `Authorization`, `Cookie`, `Set-Cookie`, `X-Application`;
- `SensitiveDataMaskingLogger` заменяет в JSON значения `password`, `login`, `email`, `token`,
  `access_token`, `refresh_token`, `encryptedToken`, `hash`, `recaptcha_response`,
  `g-recaptcha-response` на `***`.

Новое секретное поле в теле запроса нужно добавлять в регулярное выражение маскирования, иначе оно
попадёт в logcat и экспортируемые логи.

## network_security_config

`app/src/main/res/xml/network_security_config.xml`:

- cleartext разрешён глобально (`base-config`): TorrServer и Jackett пользователь указывает сам, обычно это
  `http://192.168.x.x` в LAN, а список доменов в конфиге статичный. Остальные клиенты ходят по https по своим
  URL; `127.0.0.1` и `localhost` (loopback-прокси Alloha) оставлены отдельной записью как документация;
- `trust-anchors`: системные сертификаты и `@raw/isrg_root_x1` (ресурс в `app/src/main/res/raw`).

Следствие для LAN: раньше OkHttp сверялся с этим файлом, и запрос на `192.168.x.x` по HTTP не доходил до
сокета, поэтому передача сессии по локальной сети использует CIO-клиент, см.
[local-auth-session-transfer.md](local-auth-session-transfer.md).

## Токен

Один refresh-токен, он же носитель авторизации:
`AccountSession.isAuthorized = refreshToken.isNotBlank()`. Хранение — `SecureYaniAuthPreferences`
(`SharedPreferences yani_auth_secure_preferences`), логика шифрования — `AuthTokenStorage`.

### Режимы хранения

| Режим      | Шифр                                                                                          | Когда                              |
|------------|-----------------------------------------------------------------------------------------------|------------------------------------|
| `KEYSTORE` | `KeystoreTokenCipher`: AES/GCM/NoPadding на ключе `yummy_tv_yani_auth_key` из AndroidKeyStore | По умолчанию                       |
| `FALLBACK` | `FallbackTokenCipher`: XOR-маскирование + Base64, без Keystore                                | Keystore не работает на устройстве |

Запись маркируется режимом: первый символ `*` (keystore) или `~` (fallback). Записи без метки
считаются keystore-записями (старый формат). Base64 `NO_WRAP` этих символов не содержит.

KDoc `FallbackTokenCipher`: «обфускация, а не криптография»; запись всё так же лежит в
app-private SharedPreferences, но её восстановление не зависит от системного хранилища ключей.
KDoc `TokenStorageMode`: на кастомных прошивках ТВ-боксов (SlimBox и прочие сборки) AndroidKeyStore
бывает нерабочим, иначе вход невозможен вовсе. Маска — фиксированный массив байт (`XOR`).

### Алгоритм

Чтение (`read`):

1. Пустая запись → `""`.
2. Расшифровка шифром режима записи, три попытки с паузами 0 / 300 / 1000 мс: Keystore2 на холодном
   старте может быть ещё не поднят, это не повод терять сессию.
3. Не расшифровалось, но `selfTest()` шифра проходит (шифр исправен, запись битая) → запись
   удаляется, отчёт об ошибке.
4. Не расшифровалось и `selfTest()` падает (шифр неисправен) → `onStorageFailure`, и если запись
   keystore-режима, хранилище переключается на `FALLBACK`. Запись при этом не удаляется.

Запись (`write`):

1. Пустой токен → запись удаляется.
2. Шифрование в текущем режиме. Отказ keystore → переключение на `FALLBACK` и повтор: успешный вход
   не должен превращаться в ошибку.
3. Удалось в запасном режиме → событие `auth_token_storage_degraded` (производитель, модель,
   `SDK_INT`, класс исключения). Не удалось нигде → отчёт об ошибке и ничего не сохранено.

Режим сохраняется в `token_storage_mode` и переживает перезапуск. Возврата в `KEYSTORE` нет.

Из KDoc и комментариев:

- токен удаляется только тогда, когда шифр заведомо исправен (`selfTest`), а конкретная запись всё
  равно не расшифровывается; «раньше любая ошибка keystore молча стирала сессию»;
- отчёты об ошибках хранилища обёрнуты в `runCatching`: исключение отсюда прилетело бы в
  `SupervisorJob`-scope `YaniRequestHeaderCache` и убило бы процесс.

### Жизненный цикл токена

| Событие                                          | Что происходит                                                                                                                                                                     |
|--------------------------------------------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Вход (пароль, QR/NSD, регистрация)               | `signInWithTokenInternal`: `GET /profile` с токеном → запись токена → профиль и настройки → `authTokenBackup.save`. Любая ошибка после записи откатывает сессию (`rollbackSignIn`) |
| Обновление                                       | `refreshToken()`: `GET /profile/token` → профиль → запись токена и бэкап. Не получили токен → остаёмся на кэше профиля                                                             |
| Выход                                            | `logout()`: `POST /profile/logout` (ошибка игнорируется), чистка документ-кэша пользователя, `expireAllVideos()`, бэкап, токен, аккаунт в настройках                                     |
| Старт без сессии                                 | Восстановление из Block Store через тот же `signInWithTokenInternal`                                                                                                               |
| Сервер отверг токен (401/403) при восстановлении | Запись в Block Store удаляется                                                                                                                                                     |

Принцип входа: токен — единственный носитель авторизации, поэтому он пишется первым, а любая ошибка
после записи откатывает всё целиком. Иначе приложение оставалось бы «полувошедшим»: запросы уже
авторизованы, а экран входа крутится по кругу. Профиль в кэше не критичен для входа: ошибка записи
профиля в кэш не прерывает вход, а отдаёт аккаунт из ответа.

Смена пользователя: `clearPreviousDocumentCacheIfNeeded` сравнивает прошлый `userId`, поэтому чистка
идёт до `setYaniAccount`, иначе она сравнила бы пользователя сам с собой.

## Ошибки

`ErrorHandler.parse(throwable, navigate, retryKey, owner)` приводит исключение к `ErrorItem` для UI
(ViewModel вызывает из каждого `catch`).

| Класс                      | Заголовок и текст                                                 |
|----------------------------|-------------------------------------------------------------------|
| `CancellationException`    | Пробрасывается дальше, не обрабатывается                          |
| `ResponseException` (Ktor) | По коду: 401, 403, 404, 429, 500, 502, 503, 504, иначе общий HTTP |
| `SocketTimeoutException`   | «Таймаут»                                                         |
| `IOException`              | «Нет соединения»                                                  |
| Остальное                  | Сообщение исключения или общий текст                              |

- `navigate = true` открывает экран ошибки через `INavigationManager` (`ErrorDestinationFactory`).
- `retryKey` связывает «Повторить» с действием в `RetryStorage` (`put`/`consume`/`remove`): экран
  ошибки не знает, что повторять, действие кладёт ViewModel.
- Ошибки, не связанные с сетью, при заданном `owner` уходят в аналитику корутин
  (`ErrorCoroutineAnalytics`); сетевые не репортятся, чтобы не засорять отчёты.
- Строки ошибок лежат в ресурсах `err_title_*` и `err_msg_*`, `StringProvider` читает их без
  Compose.
