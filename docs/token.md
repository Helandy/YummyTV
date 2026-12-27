# Токен приложения (`X-Application`)

Каждый запрос к `https://api.yani.tv` требует заголовок `X-Application` — публичный токен developer-приложения YummyAnime.

Если все пользователи шлют один и тот же встроенный токен, он быстро упирается в общий rate-limit API `yani.tv`. Поэтому после авторизации приложение **автоматически в фоне** подбирает или создаёт собственное developer-приложение на аккаунте пользователя и переключается на его персональный токен.

---

## Полный сценарий работы

### 1. Пользователь не авторизован (гость)

- Используется встроенный публичный токен `YaniApplicationToken.DEFAULT` (подставляется из `local.properties` при сборке релизов; в открытом репозитории его нет — по умолчанию пустая строка).
- Если пользователь ранее указал токен вручную в **Настройки → API**, используется его токен.
- Автосоздание не запускается — ручки `/apps` требуют авторизованной сессии (`Authorization: Bearer <token>`).
- Спустя **2 дня** использования на дефолтном токене без авторизации показывается одноразовый диалог с предложением войти в аккаунт (у неавторизованных пользователей общий лимит запросов; кнопка «Войти» ведёт на вкладку аккаунта).

### 2. Пользователь авторизовался (или уже авторизован на дефолтном токене)

После любого способа входа (логин/пароль, passkey, перенос сессии с телефона на ТВ, регистрация) — а также при старте для уже авторизованных пользователей — `MainViewModel` проверяет условия:

- пользователь авторизован (`isAuthorized && userId > 0`);
- активен дефолтный токен (`YaniApplicationTokenState.DEFAULT`);
- автоподбор не был отключён вручную (сбросом в настройках или закрытием диалога лимита: `yani_app_token_prompt_dismissed == false`).

Если условия выполнены, в фоне без диалогов запускается `EnsureYaniDevAppTokenUseCase` (не более 1 попытки на `userId` за сессию процесса).

### 3. Алгоритм `EnsureYaniDevAppTokenUseCase`

```mermaid
flowchart TD
    A["Вход / старт на дефолтном токене"] --> B["GET /apps?limit=100&offset=0"]
    B --> C{"Есть приложение\nс именем «YummyTV»?"}
    C -- Да --> D["GET /apps/{id} → public_token"]
    C -- Нет --> E["POST /apps\n(name = YummyTV)"]
    E -- Успех (app_id) --> F["GET /apps/{app_id} → public_token"]
    E -- Ошибка (напр. лимит приложений) --> G{"Есть другие приложения\nв списке GET /apps?"}
    G -- Да --> H["GET /apps/{first.id} → public_token"]
    G -- Нет --> I["Показать диалог о лимите\nсо ссылкой на https://yummyid.me"]
    D --> J["Тихо сохранить токен в DataStore\n+ dismissed = true"]
    F --> J
    H --> J
    J --> K["Следующие запросы к api.yani.tv\nидут с новым X-Application"]
```

Пошагово:

1. **Проверка существующих приложений (`GET /apps`)** — сначала запрашиваем список приложений на аккаунте пользователя.
2. **Переиспользование `YummyTV`** — если на аккаунте уже есть приложение с именем `YummyTV` (например, созданное на другом устройстве или до переустановки), **новое не создаётся**: запрашиваем `GET /apps/{id}` и берём его `public_token`.
3. **Создание нового (`POST /apps`)** — если `YummyTV` нет, создаём его (`name = "YummyTV"`, `description = "Personal API token for YummyTV client"`), затем получаем `public_token` через `GET /apps/{app_id}`.
4. **Фолбэк при лимите приложений** — если `POST /apps` вернул ошибку (например, на аккаунте достигнут лимит приложений), берётся **не вшитый токен**, а `public_token` **первого существующего приложения пользователя** из `GET /apps` через `GET /apps/{id}`.
5. **Диалог при невозможности получить токен** — если `POST /apps` отклонён сервером (`YaniDevAppException`) и ни одного существующего приложения с токеном получить не удалось, пользователю показывается диалог: достигнут лимит приложений, проверьте их на `https://yummyid.me/apps` (или укажите токен вручную в **Настройки → API**).
6. **Сетевая ошибка** — если не было сети или таймаут, диалог не показывается; следующая попытка выполнится при следующем запуске приложения.
7. **Немедленное применение** — после сохранения `public_token` HTTP-клиент начинает подставлять новый `X-Application` со следующего же запроса (перезапуск приложения не нужен).

### 4. Ручное управление в Настройки → API

В разделе **Настройки → API** (Mobile/iOS, TV, Desktop):

- можно ввести свой токен вручную;
- для авторизованного пользователя доступна кнопка **«Создать автоматически»**, запускающая тот же `EnsureYaniDevAppTokenUseCase` вручную.

---

## Сборка из исходников (`local.properties`)

Встроенный токен по умолчанию **не хранится в git**. Он генерируется на этапе сборки в `:core:model` (`generateYaniApplicationTokenConfig`) из файла `local.properties` в корне проекта:

```properties
yummytv.yaniApplicationToken=ВАШ_ПУБЛИЧНЫЙ_ТОКЕН
```

- В релизных сборках ключ передаётся через `local.properties` (в CI — через секрет `LOCAL_PROPS`).
- При локальной сборке без этого ключа `YaniApplicationToken.DEFAULT` равен `""` — проект собирается и запускается, а токен можно задать в `local.properties` или в **Настройки → API**.

---

## Где в коде

| Слой / назначение | Файлы |
|---|---|
| Генерация `YaniApplicationToken.DEFAULT` | `core/model/build.gradle.kts` |
| Хранение токена и флага автоподбора | `core/preferences/api/.../YaniAccountSettingsStore.kt`, `core/preferences/.../DataStoreYaniAccountSettingsStore.kt`, `core/preferences/.../YaniApplicationTokenPreference.kt` |
| Подстановка `X-Application` в запросы | `core/network/transport/.../YaniRequestHeaderCache.kt`, `core/network/transport/src/iosMain/.../IosNetworkClientsModule.kt`, `desktopApp/.../DesktopPlatformModules.kt` |
| Доменная логика (`GET /apps` → `POST /apps` → `GET /apps/{id}`) | `feature/account/domain/.../usecase/EnsureYaniDevAppTokenUseCase.kt`, `.../repository/DeveloperAppsRepository.kt` |
| HTTP-запросы `/apps` | `feature/account/data/.../network/YaniAccountApi.kt`, `.../repository/YaniDeveloperAppsRepository.kt` |
| Тихий автоподбор и диалог лимита | `feature/main/presentation/.../MainViewModel.kt`, `feature/main/ui-mobile/.../YaniAppTokenMobileDialog.kt`, `feature/main/ui-tv/.../YaniAppTokenTvDialog.kt`, `feature/main/ui-desktop/.../YaniAppTokenDesktopDialog.kt` |
| Кнопка в Настройки → API | `feature/settings/presentation/.../SettingsViewModel.kt`, `feature/settings/ui-mobile/.../SettingsMobileApiContent.kt`, `feature/settings/ui-tv/.../ApiSettingsPanel.kt`, `feature/settings/ui-desktop/.../SettingsCategoryDesktopScreen.kt` |
