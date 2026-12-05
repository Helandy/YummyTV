# Статическое S3/CDN-зеркало: опциональные данные приложения

Приложение **не требует собственного бэкенда** для сборки и работы: если вы склонировали
репозиторий, достаточно стандартной сборки без настройки S3 — `yani`, плееры (Kodik, Alloha, CVH и
др.), превью серий из Kodik и скриншоты из `yani` работают из коробки.

Опциональный модуль `:external:s3mirror` позволяет подключить собственное статическое хранилище (S3,
R2, nginx, CDN) с предрасчитанными JSON-снапшотами и копиями картинок. Подробная настройка —
в [s3mirror.md](s3mirror.md).

## Что даёт подключённое S3-зеркало (и что работает без него)

- **Метаданные серий TMDB (`tmdb/<malId % 100>/<malId>.json`)** — названия, описания и кадры серий.
  Без S3 экран деталей работает без описаний, превью серий берутся у Kodik, а скриншоты — у `yani`.
- **Наличие внешних озвучек и 4K (`availability/<malId % 100>/<malId>.json`,
  `availability/ongoing.json`, `availability/mirrors.json`)** — индекс озвучек (AiLiberty,
  AniLibria, Amedia, AniDub, AnimeON, Mikai, Animevost, Animebesst, Dreamerscast, Sameband,
  StudioMIR, Aniboom, AniStar, 4K). Без S3 возвращается пустой список без ошибок; основные плееры
  (`yani`, Kodik, Alloha, CVH, Torrent) работают как обычно.
- **Резервная копия каталога `yani` и флагов серий (`catalog/...`, `tenrai/...`)** — используется
  только при недоступности `api.yani.tv` или Tenrai. Без S3 запросы идут напрямую в `api.yani.tv` и
  Tenrai.
- **Копии картинок (`posters/mega/<id>.avif`, `still/<hash[:2]>/<hash>.avif`) и сезонный декор (
  `static/<file>`)** — запасной источник картинок при недоступности `static.yani.tv` /
  `image.tmdb.org`. Без S3 постеры грузятся напрямую с `yani`, а сезонный декор аватарки не
  накладывается.

## Контракт файлов на S3

1. **Постеры**: `/posters/mega/<id>.avif` (`<id>` — числовой идентификатор постера из URL `yani`).
2. **Кадры серий**: `/still/<hash[:2]>/<hash>.avif`, где `hash` — первые 20 hex-символов SHA-1 от
   пути кадра TMDB (`/abc.jpg`).
3. **Сезонный декор**: `/static/halloween-avatar-decor.webp`, `/static/new-year-avatar-decor.webp`.
4. **TMDB**: `/tmdb/<malId % 100>/<malId>.json` (с `Content-Encoding: gzip`).
5. **Наличие и зеркала**: `/availability/ongoing.json`, `/availability/<malId % 100>/<malId>.json`,
   `/availability/mirrors.json`.
6. **Резерв каталога и флагов**: `/catalog/search-index.json`, `/catalog/...`,
   `/tenrai/<malId % 100>/<malId>.json`.

## Как подключить своё хранилище

Добавьте в `local.properties` (файл в `.gitignore`):

```properties
yummytv.s3MirrorBaseUrl=https://cdn.example.com
yummytv.s3MirrorToken=
```

Допускается несколько URL через запятую (`основной,запасной`): при сетевом сбое или `5xx`/`403`
клиент переключится на запасной URL и запомнит выбор на текущий запуск приложения.
