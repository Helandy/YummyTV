# Запуск и сборка YummyTV под Desktop

Документ описывает локальный запуск, настройку плеера (`libvlc`), тестирование и сборку установщиков Desktop-версии (`:desktopApp`, Compose Desktop) под macOS, Windows и Linux.

Связанные документы:

- [kmp-structure.md](kmp-structure.md) — структура KMP-модулей, граф Koin и матрица экранов Android vs Desktop.
- [release-and-ci.md](release-and-ci.md) — релизный процесс и CI.
- [ios-build.md](ios-build.md) — сборка iOS-версии.

## Требования

- **JDK 21** — в `:desktopApp` задан `jvmToolchain(21)`, для упаковки установщиков используется `jpackage` из JDK 21.
- **Android SDK** — нужен Gradle для конфигурации общих KMP-модулей с Android-таргетом (версия `android-compileSdk` указана в [gradle/libs.versions.toml](../gradle/libs.versions.toml)). При работе из Android Studio подхватывается автоматически; в CLI нужен `ANDROID_HOME` или `sdk.dir` в `local.properties`.
- **VLC 3 (`libvlc`)** — требуется для воспроизведения видео в плеере (`:feature:player:desktop-engine`). Для локального запуска достаточно установленного в системе VLC; для сборки автономного установщика runtime упаковывается скриптом [scripts/fetch_desktop_vlc.py](../scripts/fetch_desktop_vlc.py).
- **Python 3** — для подготовки `libvlc` и скриптов проверки KMP/маршрутов.
- **Linux (дополнительно для сборки пакетов)**:
  ```bash
  sudo apt-get update && sudo apt-get install -y rpm fakeroot libvlc5 vlc-plugin-base
  ```

## Быстрый запуск (разработка)

### Из терминала

```bash
./gradlew :desktopApp:run
```

Если нужно передать диплинк или аргумент при старте:

```bash
./gradlew :desktopApp:run --args="yummytv://..."
```

### Из Android Studio / IntelliJ IDEA

1. Открой [desktopApp/src/main/kotlin/su/afk/yummy/tv/desktop/Main.kt](../desktopApp/src/main/kotlin/su/afk/yummy/tv/desktop/Main.kt) и нажми **Run** рядом с `fun main(args: Array<String>)`, **или**
2. Запусти Gradle-задачу `:desktopApp:run` во вкладке Gradle.

## Настройка libVLC (плеер)

Плеер (`VlcLibraryLocator` в `:feature:player:desktop-engine`) ищет нативные библиотеки `libvlc` и папку `plugins/` в следующем порядке:

1. **Встроенный runtime внутри пакета** — `<compose.application.resources.dir>/vlc` (появляется автоматически при сборке, если подготовлена папка `desktopApp/vlc-resources/`).
2. **Переменная окружения `YUMMY_VLC_PATH`** — путь к каталогу VLC (где лежат `libvlc.*` или подпапка `lib/` и `plugins/`).
3. **Системный VLC**:
   - **macOS**: `/Applications/VLC.app/Contents/MacOS`
   - **Windows**: `C:\Program Files\VideoLAN\VLC` или `C:\Program Files (x86)\VideoLAN\VLC`
   - **Linux**: системные библиотеки (`libvlc5`, `vlc-plugin-base`).

> Если `libvlc` не найден, приложение запустится и навигация будет работать, но воспроизведение видео вернёт ошибку загрузки библиотеки.

### Подготовка встроенного libVLC для установщиков

Перед сборкой `.dmg` / `.exe` / `.msi` / `.deb` / `.rpm` запусти скрипт подготовки бинарников VLC 3:

```bash
python3 scripts/fetch_desktop_vlc.py
```

Дополнительные флаги:

- `--from-system` — на macOS скопировать библиотеки из уже установленного `/Applications/VLC.app` без скачивания DMG:
  ```bash
  python3 scripts/fetch_desktop_vlc.py --from-system
  ```
- `--target <target>` — явно указать платформу (`macos-arm64`, `macos-x64`, `windows-x64`, `linux-x64`, `linux-arm64`).

Скрипт раскладывает библиотеки в `desktopApp/vlc-resources/<target>/vlc/` (каталог добавлен в `.gitignore`). В [desktopApp/build.gradle.kts](../desktopApp/build.gradle.kts) эта папка автоматически подключается как `appResourcesRootDir`, если существует.

## Сборка дистрибутивов и установщиков

`jpackage` собирает пакеты только под текущую ОС и архитектуру хоста (кросс-сборка установщиков между ОС не поддерживается).

### Команды сборки

| Платформа / цель | Команда Gradle | Куда складывается результат |
|---|---|---|
| **macOS** (`.dmg`) | `./gradlew :desktopApp:packageDmg` | `desktopApp/build/compose/binaries/main/dmg/` |
| **Windows** (`.exe`, `.msi`) | `./gradlew :desktopApp:packageExe :desktopApp:packageMsi` | `desktopApp/build/compose/binaries/main/exe/` и `msi/` |
| **Linux** (`.deb`, `.rpm`) | `./gradlew :desktopApp:packageDeb :desktopApp:packageRpm` | `desktopApp/build/compose/binaries/main/deb/` и `rpm/` |
| **Распакованное приложение** (без установщика) | `./gradlew :desktopApp:createDistributable` | `desktopApp/build/compose/binaries/main/app/` |
| **Собрать и сразу запустить distributable** | `./gradlew :desktopApp:runDistributable` | — |

### Версия и метаданные

- Версия берётся из `yummytv.versionName` в [gradle.properties](../gradle.properties):
  - для `jpackage` (`packageVersion`) строка приводится к формату `X.Y.Z` (суффикс `-beta` отбрасывается);
  - полная версия (`yummytv.versionName`) записывается в ресурс `yummytv-version.txt` и отображается внутри приложения.
- Иконки и конфигурация пакета (`bundleID = "su.afk.yummy.desktop"`, схема диплинков `yummytv://`, модули JDK для `jlink`) описаны в блоке `compose.desktop` файла [desktopApp/build.gradle.kts](../desktopApp/build.gradle.kts).
- Модули источников `source/*` и `external/*` управляются переключателями `yummytv.source.*` / `yummytv.external.*` в [gradle.properties](../gradle.properties) и автоматически попадают в граф Koin через задачу `generateKoinGraph`.

### Подпись и запуск unsigned-сборок

Локальные и CI-сборки выпускаются **без подписи (unsigned)**.

- **macOS**: при первом запуске установленного `YummyTV.app` Gatekeeper может заблокировать приложение. Разрешите запуск в *Системные настройки → Конфиденциальность и безопасность* или снимите атрибут карантина:
  ```bash
  xattr -dr com.apple.quarantine /Applications/YummyTV.app
  ```
- **Windows**: SmartScreen может показать предупреждение — нажмите *Подробнее → Выполнить в любом случае*.

## Тесты и проверки

Запуск unit- и UI-тестов Desktop и общих JVM-модулей (как в CI):

```bash
./gradlew :core:model:jvmTest desktopTest :desktopApp:test :desktopApp:classes
```

Дополнительные проверки репозитория:

```bash
# Проверка паритета маршрутов Navigation 3 (Android vs Desktop)
python3 scripts/check_desktop_routes.py

# Проверка KMP-границ
python3 scripts/check_shared_logic.py
```

## Где приложение хранит данные

- **Настройки, БД и кэш**: `~/.yummytv` (`app_settings.preferences_pb`, SQLite-база Room, папка `~/.yummytv/cache`).
- **Токены и секреты**: системное хранилище ключей ОС (`OsKeychainSecretStore` — Keychain на macOS, Credential Manager на Windows, Secret Service на Linux).
- **Геометрия окна и поведение трея** (`stayInTray`): `java.util.prefs.Preferences` (узел `su/afk/yummy/desktop`).

## CI и релизы

- [.github/workflows/kmp.yml](../.github/workflows/kmp.yml) — на PR запускает тесты на `ubuntu-latest`, `windows-latest` и `macos-latest`; при ручном запуске (`workflow_dispatch`) дополнительно подтягивает `libvlc` и собирает unsigned-установщики с `SHA-256`.
- [.github/workflows/release.yml](../.github/workflows/release.yml) — джоба `build-desktop` при релизе собирает `.dmg`, `.exe`, `.msi`, `.deb` и `.rpm` и прикладывает их к Draft GitHub Release.
