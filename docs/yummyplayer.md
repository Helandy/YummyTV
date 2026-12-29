# YummyPlayer

Собственный балансер YummyAnime (`yummyplayer.me`, `data.player = "Плеер Yummy"`, `player_id = 12`).
Код: опциональный JVM-модуль `source/yummyplayer/data` (флаг `yummytv.source.yummyplayer=true` в
`gradle.properties`).

## Как приходит из API yani

Cерии приходят в `GET /anime/{id}/videos` с `iframe_url` вида:

```
https://yummyplayer.me/player/{animeId}/{episode}?default_audio={studioId}&hide=...
```

Поддерживаются также тестовый поддомен `test.yummyplayer.me`, дробные номера серий (`12.5`) и
протокол-относительные ссылки (`//yummyplayer.me/...`). Признак в `PlayerUrlUtils.kt`:
`isYummyPlayerUrl()` → подстрока `yummyplayer.me/player/`.

## Протокол резолва (`YummyPlayerExtractor`)

1. **Страница плеера** —
   `GET https://{host}/player/{animeId}/{episode}?default_audio=...&parent_origin=https%3A%2F%2Fru.yummyani.me`
   с заголовком `Referer: https://ru.yummyani.me/`. Из HTML извлекается
   `<meta name="yp-token" content="...">`
   (плейсхолдеры `<!--#...` отбрасываются) и `Set-Cookie`.
   > Важно: без `Referer: https://ru.yummyani.me/` и `parent_origin` эндпоинт `/api/media/...`
   > отвечает `401 {"detail":"Invalid player token"}`.
2. **Метаданные серии** — `GET https://{host}/api/media/{animeId}/episodes/{episode}` с заголовками
   `X-Player-Token`, `Referer`, `Origin: https://{host}`, `Accept: application/json` и cookies.
    - `404` → `PlayerStreamResolveResult.Unavailable(VideoNotFound)`.
    - JSON содержит:
        - `url` — путь к DASH-манифесту (`.../manifest/<hash>/manifest.mpd`);
        - `bases` — список зеркал CDN (например `https://zou.dothe.bid/data`,
          `https://z.tut-video.net/data`);
        - `k` — 32 байта ключевого материала в base64;
        - `default_audio` — идентификатор дорожки по умолчанию (`"original"` или `studio` id);
        - `tracks` — список дорожек (`id`, `type`, `studio`, `title`, `language`).
3. **Загрузка манифеста** — относительный путь `manifestRelPath` вычисляется снятием префикса из
   `bases`
   (с фолбэком по `/{animeId}/{episode}/` на случай ротации хоста `url`). Манифест скачивается с
   перебором зеркал через `PlayerHttpClient.getBytes(...)` (без лишних аллокаций `String`). При
   временных сетевых или `5xx`-сбоях выполняется один повторный проход по `bases`; если все зеркала
   ответили `404`, возвращается `Unavailable(VideoNotFound)`.
4. **Озвучка и качества** (`YummyPlayerMpdUtils`):
    - Все озвучки серии лежат в одном MPEG-DASH `.mpd` как отдельные
      `<AdaptationSet contentType="audio">`
      с ролью `<Role schemeIdUri="urn:yummy:alias" value="alias:<trackId>"/>`.
    - `YummyPlayerExtractor` сопоставляет `default_audio` (сначала из query-параметра `iframe_url`,
      затем из JSON) с `track.studio` / `track.id` / `"original"` и оставляет в `.mpd` только нужную
      аудиодорожку с ролью `urn:mpeg:dash:role:2011` = `main`. Это гарантирует выбор запрошенной
      озвучки в Media3 независимо от локали устройства.
    - Высоты видео (`480`, `720`, `1080`, кодек `av01` + аудио `opus`) извлекаются из видео
      `<Representation>` и формируют лестницу качеств (`auto`, `480p`, `720p`, `1080p`), где каждое
      фиксированное качество указывает на тот же прокси с `?h=<height>`.

## Обфускация и шифрование (`YummyPlayerCrypto`)

DRM (Widevine / ClearKey) не используется — защита реализована двумя байтовыми преобразованиями:

1. **BMP-обёртка**: URL, подходящие под `(?:^|/)enc/.+\.m4s$` или
   `(?:^|/)manifest/[^/]+/manifest\.mpd$`, запрашиваются на CDN с расширением `.bmp`. После проверки
   сигнатуры `0x42 0x4D` (`"BM"`) и длины `>= 54` отрезаются первые 54 байта.
2. **AES-128-CTR на путях с `/enc/`**:
    - Вывод ключа из `k` (32 байта): `digest = SHA-256(k[0..15] || "yp-k1")`,
      `aesKey = k[16..31] XOR digest[0..15]`.
    - В буфере сегмента (после снятия BMP-заголовка) байты `[0..15]` — 128-битный counter/IV,
      байты `[16..]` — шифротекст, расшифровываемый `AES/CTR/NoPadding`.
3. Нешифрованные файлы (например ASS-субтитры `subtitles/dialogue_*.ass`) отдаются без `.bmp`
   -подмены
   и без дешифровки.

## Локальный loopback-прокси (`YummyPlayerLoopbackProxy`)

Плеер Media3 (и Desktop mpv) получает стандартный URL MPEG-DASH:

```
http://127.0.0.1:<port>/s/<sessionId>/<animeId>/<episode>/manifest/<hash>/manifest.mpd[?h=720]
```

Поскольку в MPD задано `<BaseURL>../../</BaseURL>`, Media3 автоматически запрашивает сегменты
`enc/video/.../init.m4s`, `00001.m4s` и аудио по
`http://127.0.0.1:<port>/s/<sessionId>/<animeId>/<episode>/...`
без переписывания URL внутри XML.

### Особенности и гарантии стабильности

- **Явный IPv4-биндинг (`127.0.0.1`)**: на Android `InetAddress.getLoopbackAddress()` возвращает
  IPv6 `[::1]`, что даёт `ConnectException` при обращении к `127.0.0.1`. Сокет создаётся явно через
  `InetAddress.getByAddress(byteArrayOf(127, 0, 0, 1))`. Cleartext для `127.0.0.1` разрешён в
  `app/src/main/res/xml/network_security_config.xml`.
- **Failover по зеркалам `bases`**: при сбое или не-2xx от CDN прокси переходит на следующее зеркало
  и запоминает рабочий индекс в `Session.preferredBaseIndex`, чтобы не тратить время на мёртвый узел
  на каждом сегменте.
- **Отсутствие утечек и падений**:
    - Активные клиентские сокеты отслеживаются в `activeClients` и принудительно закрываются при
      `releaseSession()` (вызывается из `DefaultPlayerStreamRepository.releaseStreamSessions()` при
      выходе из плеера, смене серии или переключении балансера), чтобы блокирующие чтения не висели
      до
      таймаута.
    - Обрывы клиента (`IOException` при быстрой перемотке или отмене буферизации) ловятся внутри
      обработчика сокета, а на `CoroutineScope` навешен `CoroutineExceptionHandler` — сбой
      отдельного
      подключения никогда не роняет приложение.
    - Загрузки сегментов ограничены семафором (`MAX_CONCURRENT_REQUESTS = 8`) и используют
      `runSuspendCatching`, чтобы отмена корутины не проглатывалась.
    - Хранится LRU из не более 4 сессий; все запросы валидируются на отсутствие path traversal
      (`..`,
      `%2e`, `\`) и выход за пределы `episodePrefix`.
    - Поддерживаются `GET`, `HEAD` и байтовые `Range`-запросы (`206 Partial Content`, `416`).

## Тесты и проверка

Модуль `source/yummyplayer/data` покрыт unit-тестами (`BaseUnitTest`, без выхода в сеть):

- `YummyPlayerCryptoTest` — вывод ключа `SHA-256`+XOR, снятие BMP-заголовка, `AES-128-CTR`,
  классификация путей.
- `YummyPlayerMpdUtilsTest` — извлечение высот, фильтрация аудио по alias и роли `main`, фильтрация
  высоты видео.
- `YummyPlayerLoopbackProxyTest` — `GET`/`HEAD`, `Range` (`206`/`416`), failover и липкий индекс
  CDN, passthrough субтитров, path-traversal/security (`403`/`404`/`405`/`502`), обрыв клиента,
  принудительное закрытие висящих сокетов при `release()`, параллельная загрузка и вытеснение LRU.
- `YummyPlayerExtractorTest` — полный сценарий резолва, проброс cookies и `X-Player-Token`,
  `test.yummyplayer.me`, дробные серии, ротация хоста манифеста, ветки `404`/`401`/ошибок без
  запуска прокси.

Запуск:

```bash
./gradlew :source:yummyplayer:data:test :feature:player:extractor:test :core:common:jvmTest
```

Быстрая проверка на устройстве/эмуляторе через диплинк (см. [deeplinks.md](deeplinks.md)):

```bash
adb shell am start -a android.intent.action.VIEW -d "yummytv://play/468?balancer=yummy&episode=1"
```
