# Сборка YummyTV под iOS

Документ описывает локальную сборку iOS-приложения (`iosApp` + `iosShared`): от запуска на симуляторе до выпуска unsigned `.ipa` для раздачи пользователям без платного Apple Developer Account.

## Требования

- **macOS** на Apple Silicon (M1/M2/M3/M4) — проект собирает таргеты `iosArm64` (реальные устройства) и `iosSimulatorArm64` (симулятор). Таргет `iosX64` (Intel-симуляторы) не используется.
- **Xcode 16+** с установленным iOS SDK (`iphoneos` и `iphonesimulator`).
- **JDK 21** (для Gradle и Kotlin/Native).

## Как устроена сборка

- Точка входа для Xcode — [iosApp/iosApp.xcodeproj](../iosApp/iosApp.xcodeproj).
- В Build Phases таргета `iosApp` прописан шаг `Compile Kotlin Framework`, который запускает:
  ```bash
  ./gradlew :iosShared:embedAndSignAppleFrameworkForXcode
  ```
  Он сам собирает `YummyKit.framework` под нужную конфигурацию (`Debug` / `Release`) и архитектуру (`iosArm64` / `iosSimulatorArm64`), а также упаковывает Compose Resources всех KMP-модулей.
- Метаданные приложения (имя, версия, ориентации, схема диплинков `yummytv://`, ATS) находятся в [iosApp/iosApp/Info.plist](../iosApp/iosApp/Info.plist).
- Иконка приложения — в `iosApp/iosApp/Assets.xcassets/AppIcon.appiconset` (1024×1024).

## Сборка unsigned `.ipa` для раздачи (без платного аккаунта)

Для выпуска готового `.ipa` (совместимого с SideStore, AltStore, Sideloadly, TrollStore, Feather/ESign) есть две Gradle-команды (вызывают [scripts/build-ios-ipa.sh](../scripts/build-ios-ipa.sh)):

- **Debug** (быстрая сборка для тестирования на iPhone):
  ```bash
  ./gradlew :iosShared:assembleIosDebugIpa
  ```
  Результат: `build/outputs/ipa/YummyTV-<version>-debug-unsigned.ipa`

- **Release** (оптимизированная сборка для раздачи пользователям):
  ```bash
  ./gradlew :iosShared:assembleIosReleaseIpa
  ```
  Результат: `build/outputs/ipa/YummyTV-<version>-release-unsigned.ipa`

Те же сборки можно запускать напрямую скриптом: `./scripts/build-ios-ipa.sh debug` или `./scripts/build-ios-ipa.sh release`.

> Задача `:iosShared:embedAndSignAppleFrameworkForXcode` вызывается самим Xcode внутри Build Phase (ей нужны переменные окружения Xcode `CONFIGURATION`, `SDK_NAME`, `ARCHS`), поэтому из терминала для сборки `.ipa` используются `assembleIosDebugIpa` / `assembleIosReleaseIpa`.

Что делает сборка:
1. Читает `yummytv.versionName` и `yummytv.versionCode` из `gradle.properties` и прописывает их в `Info.plist` внутри собранного `.app`.
2. Собирает `Debug` или `Release` `YummyTV.app` под `generic/platform=iOS` (`iosArm64`) без подписи (`CODE_SIGNING_ALLOWED=NO CODE_SIGNING_REQUIRED=NO CODE_SIGN_IDENTITY=""`).
3. Упаковывает `Payload/YummyTV.app` в архив `build/outputs/ipa/YummyTV-<version>-<debug|release>-unsigned.ipa`.
4. Печатает размер файла и `SHA-256`.

> Первая Release-линковка `YummyKit.framework` (`:iosShared:linkReleaseFrameworkIosArm64`) занимает около 4–6 минут из-за LLVM-оптимизаций Kotlin/Native. Повторные сборки быстрее благодаря кэшу Gradle.

### Поднятие версии перед релизом

Достаточно обновить `yummytv.versionName` и `yummytv.versionCode` в [gradle.properties](../gradle.properties) — скрипт сборки автоматически подставит их в `CFBundleShortVersionString` / `CFBundleVersion` итогового `.ipa`.

## Запуск на реальном iPhone через Xcode

1. Открой `iosApp/iosApp.xcodeproj` в Xcode.
2. Перейди в таргет `iosApp` → **Signing & Capabilities**.
3. В поле **Team** выбери свой Apple ID (подойдёт бесплатный аккаунт — подпись действует 7 дней). Если `su.afk.yummy.ios` занят другой командой, временно измени **Bundle Identifier** (например, `su.afk.yummy.ios.dev`).
4. Подключи iPhone, включи на нём *Настройки → Конфиденциальность и безопасность → Режим разработчика*.
5. Выбери iPhone в списке устройств сверху и нажми **Run (`Cmd+R`)**.

## Сборка под iOS Simulator (CLI)

Так как `iosX64` не подключён, при сборке из командной строки обязательно передавать `ARCHS=arm64 ONLY_ACTIVE_ARCH=YES`:

```bash
xcodebuild \
  -project iosApp/iosApp.xcodeproj \
  -scheme iosApp \
  -configuration Debug \
  -destination 'generic/platform=iOS Simulator' \
  -derivedDataPath build/iosDerivedData \
  ARCHS=arm64 \
  ONLY_ACTIVE_ARCH=YES \
  CODE_SIGNING_ALLOWED=NO \
  build
```

## Проверка DI и тестов `iosShared`

Перед выпуском сборки рекомендуется прогнать iOS-тесты Koin-графа (проверяют сборку всех 22 фич, `MobileMainGraph`, `PlayerViewModel.Factory` и репозиториев плеера):

```bash
./gradlew --no-daemon :iosShared:iosSimulatorArm64Test
```

## Особенности текущей iOS-сборки

- Плеер работает на нативном `AVPlayer` (`AVPlayerLayer` в `UIKitView`) с общим Compose UI из `:feature:player:ui-mobile`.
- Поддерживаются 8 экстракторов: `Kodik`, `Alloha`, `CVH`, `Sibnet`, `VK`, `Rutube`, `Aksor`, `Zedfilm`.
- `YummyPlayer` (MPEG-DASH с локальным HTTP-прокси) в iOS-сборку не включён, так как `AVPlayer` не воспроизводит MPEG-DASH.
- В `Info.plist` включён `NSAppTransportSecurity -> NSAllowsArbitraryLoads = true`, чтобы iOS не блокировал HTTP-редиректы и CDN балансеров.
- Инструкция по установке `.ipa` для пользователей: [ios-install.md](ios-install.md).
