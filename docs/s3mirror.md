# S3 / CDN статическое зеркало (`:external:s3mirror`)

Опциональный модуль для загрузки статики (постеры `posters/mega/<id>.avif`, кадры серий
`still/<hash[:2]>/<hash>.avif`, сезонный декор аватарки `static/<file>`) и JSON-снапшотов (`tmdb`,
`catalog`, `tenrai`, `availability`) напрямую по HTTP/HTTPS из публичного
S3-бакета или CDN.

> Без настройки S3-зеркала (или при `yummytv.external.s3mirror=false`) приложение собирается и
> работает штатно: каталог, плееры Kodik/Alloha/CVH и превью серий не требуют S3.

## Как устроено

- **Модуль `:external:s3mirror`** — чистый Kotlin поверх общего `OkHttpClient` из `:core:network`.
- При недоступности Yani главная загружает публичную ленту из `catalog/feed.json`.
  Краулер обновляет её вместе с расписанием. Личная история просмотров в зеркало не попадает.
- Подключается в [settings.gradle.kts](../settings.gradle.kts) через `externalEnabled("s3mirror")`
  (можно выключить свойством `yummytv.external.s3mirror=false` в `gradle.properties`).
- Поддерживает несколько базовых URL через запятую (например, сначала CDN/Cloudflare R2, затем
  запасное зеркало).
- **Запоминание сбоя на 1 запуск приложения (`S3MirrorEndpointSelector`)**: если первое зеркало
  недоступно (сетевой сбой, таймаут, TLS, HTTP `5xx`/`403`), клиент переключается на запасное и
  запоминает этот порядок в памяти до перезапуска приложения (для JSON-снапшотов, постеров, кадров и
  декора). HTTP `404` зеркало не понижает. При следующем запуске снова пробуется первое зеркало.
- Для крупных снапшотов (`catalog/search-index.json` и `availability/ongoing.json`) используется
  дисковый кэш в `filesDir/s3mirror/` с проверкой `If-None-Match` (`ETag`) и TTL 15 минут. Все
  `*.json` отдаются с `Content-Encoding: gzip` и распаковываются `OkHttp` прозрачно.

## Настройка через `local.properties`

```properties
# Публичный базовый URL S3-бакета или CDN (допускается несколько через запятую: основной,запасной)
yummytv.s3MirrorBaseUrl=https://cdn.example.com,https://mirror2.example.com

# Имя и значение опционального защитного заголовка для WAF (пусто = не отправляется)
yummytv.s3MirrorHeaderName=
yummytv.s3MirrorToken=

# Флаги приоритета для картинок: true = сначала S3, false = S3 запасным после yani/TMDB
yummytv.s3PostersFirst=false
yummytv.s3StillsFirst=false
```

## Удалённое переопределение через Varioqub

Для уже выпущенных клиентов `yummytv.s3MirrorBaseUrl` и `yummytv.s3MirrorToken` можно перезаписать
без обновления APK через флаги Varioqub `s3_mirror_base_url` и `s3_mirror_token`
(см. [varioqub-config.md](varioqub-config.md)).

## Проверка

```bash
./gradlew :core:model:jvmTest :external:s3mirror:testDebugUnitTest --console=plain
```
