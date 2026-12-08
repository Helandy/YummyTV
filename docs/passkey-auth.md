# Вход и создание ключей доступа (Passkey / WebAuthn)

Мобильная версия умеет создавать ключи доступа (Passkey) для текущего аккаунта Yani и входить по ним
через
системный [Android Credential Manager](https://developer.android.com/identity/sign-in/credential-manager)
(Google Password Manager, Samsung Pass, Bitwarden, 1Password и другие провайдеры).

Работает только в мобильном интерфейсе на Android 9+ (API 28+, `isPasskeySupportedOnDevice()`) и по
умолчанию **скрыто** настройкой **Настройки → API → «Показывать вход по ключу»**
(`YaniAccountSettingsStore.yaniPasskeyAuthVisible`, ключ `yani_passkey_auth_visible = false`), пока
API Yani не разрешит авторизацию сторонним приложениям через `assetlinks.json`. При включённом
переключателе появляются:

- **вход**: кнопка «Войти по ключу доступа» на карточке логина (`AccountMobileScreen`) и в шторке
  добавления / повторного входа зрителя (`MobileAccountChooserSheet` → `MobileAccountAddForm`);
- **создание ключа**: блок «Ключи доступа (Passkey)» на экране редактирования профиля
  (`ProfileEditMobileScreen`).

На Android 7–8.1 (API 24–27) и на ТВ кнопки не показываются. На ТВ авторизация идёт с телефона по
локальной сети, см. [local-auth-session-transfer.md](local-auth-session-transfer.md).

## Контракт Yani API

Все ручки лежат на `https://api.yani.tv` (`YANI_BASE_URL`) и вызываются через `YaniAccountApi` с
`expectSuccess = false`, чтобы разбирать текст и код отказа через `toYaniError()`.

| Метод  | Путь                          | Авторизация | Назначение                                                        |
|--------|-------------------------------|-------------|-------------------------------------------------------------------|
| `GET`  | `/profile/passkeys/gen`       | `Bearer`    | Параметры `PublicKeyCredentialCreationOptions` для создания ключа |
| `POST` | `/profile/passkeys`           | `Bearer`    | Сохранение созданного ключа (`attestation_object`, `public_key`)  |
| `GET`  | `/profile/passkeys/challenge` | не нужна    | Одноразовый `challenge` и его числовой `id` для входа             |
| `POST` | `/profile/passkeys/auth`      | не нужна    | Проверка подписи `challenge` и обмен на сессионный `token`        |

Ручки списка (`GET /profile/passkeys`, в Swagger схема `response: null`) и удаления
(`DELETE /profile/passkeys/{id}`) в клиенте пока не используются.

### Тонкости протокола и кодировок

Между форматом ответов Yani и JSON-схемой WebAuthn Level 3, которую принимает Android Credential
Manager (`CreatePublicKeyCredentialRequest` и `GetPublicKeyCredentialOption`), есть несколько
расхождений.
Все преобразования собраны в `YaniPasskeyMapper.kt` и `PasskeyBase64Utils.kt`:

1. **Base64 против Base64URL без паддинга.** Сервер отдаёт `challenge` (в `/gen` и `/challenge`) в
   обычном Base64 с символами `+`, `/` и `=`. Credential Manager требует строгий Base64URL без `=`.
   `normalizeToBase64UrlNoPad()` принимает любой вариант (Base64 и Base64URL, с `=` и без) и
   перекодирует байты в Base64URL без паддинга.
2. **`user.id` в `/profile/passkeys/gen` — UTF-8 строка, а не Base64.** Веб-клиент Yani передаёт
   `user.id` в `navigator.credentials.create` через `new TextEncoder().encode(user.id)`. Поэтому
   клиент кодирует UTF-8 байты строки `user.id` в Base64URL без `=` (`encodeUtf8ToBase64UrlNoPad`),
   а не декодирует её как Base64. Иначе `userHandle` при последующем входе содержал бы искажённые
   байты и сервер не нашёл бы пользователя.
3. **`rpId` при входе.** `GET /profile/passkeys/challenge` возвращает только `{ challenge, id }` без
   домена проверяющей стороны, а в `GetPublicKeyCredentialOption` поле `rpId` обязательно. По
   умолчанию берётся хост `YANI_BASE_URL` (`api.yani.tv`, как в примере Swagger для `/gen`); если в
   текущей сессии уже вызывался `/profile/passkeys/gen`, `YaniPasskeyRepository` запоминает
   пришедший
   оттуда `rp.id` в `lastKnownRpId` (на случай зеркала или смены RP-домена). Если сервер начнёт
   присылать `rp_id` прямо в `/challenge`, `YaniPasskeyChallengeDto.rpId` подхватится первым.
4. **`need_json: true` с `@EncodeDefault`.** В `POST /profile/passkeys/auth` без `need_json: true`
   сервер выставляет токен только в HTTP-cookie, а `response.token` оставляет пустым. В
   `YaniApiJson`
   дефолтные значения полей не сериализуются (`encodeDefaults = false`), поэтому поле `needJson` в
   `YaniPasskeyAuthBodyDto` помечено `@EncodeDefault` — так же, как в `YaniLoginBodyDto`.
5. **`user_handle` при отсутствии в ответе ключа.** Если аутентификатор вернул `userHandle: null`, в
   `POST /profile/passkeys/auth` отправляется пустая строка `""` (по схеме Yani поле строковое, так
   же ведёт себя веб-клиент).
6. **Ответ `POST /profile/passkeys`.** При успехе сервер возвращает HTTP 200 с `{"response": null}`,
   поэтому признаком успеха служит `response.status.isSuccess()`, без чтения поля `response`.

### Резервное извлечение открытого ключа из CBOR `attestationObject`

`POST /profile/passkeys` требует в `response` не только `attestation_object` и `client_data_json`,
но и отдельно выделенные `public_key` (SubjectPublicKeyInfo DER в Base64URL),
`public_key_algorithm` (COSE `alg`, например `-7` для ES256) и `authenticator_data`.

Google Password Manager кладёт эти поля прямо в `registrationResponseJson`, но сторонние провайдеры
Credential Manager имеют право вернуть только обязательные по стандарту `attestationObject` и
`clientDataJSON`. На этот случай `PasskeyAttestationUtils.extractPasskeyAttestationKeyData()`
разбирает CBOR-контейнер `attestationObject` напрямую:

1. читает байтовый массив `authData` (это и есть `authenticatorData`);
2. проверяет бит `AT` (`0x40` во флагах байта `32`), пропускает `aaguid` (16 байт) и `credentialId`
   длины `uint16be(authData[53..54])`;
3. декодирует CBOR-карту `COSE_Key`, достаёт `alg` (ключ `3`) и собирает DER `SubjectPublicKeyInfo`
   для `EC2 P-256` (`kty = 2, crv = 1`), `RSA` (`kty = 3`) или `OKP Ed25519` (`kty = 1, crv = 6`).

## Архитектура и поток MVI

`CredentialManager` требует `Activity`-контекст для показа системного окна, поэтому Presentation не
зависит от `androidx.credentials`: запуск системного диалога оформлен одноразовым MVI `Effect`, а
результат возвращается обратно через `Event`.

### Вход (`AccountViewModel`)

1. `Event.PasskeyLoginSelected` → скрывает клавиатуру (`Effect.HideKeyboard`), поднимает
   `state.isPasskeyLoading = true`, запрашивает challenge через `GetPasskeyLoginRequestUseCase`.
2. При успехе шлёт `Effect.LaunchPasskeyLogin(challengeId, requestJson)`.
3. UI (`AccountMobileScreen` или `MobileAccountAddForm`) вызывает `launchPasskeyLoginFlow(...)` в
   `PasskeyCredentialClient.kt`. Контекст разворачивается через `Context.findActivity()`, чтобы
   вызов работал и внутри `ModalBottomSheet` (где `LocalContext.current` — `ContextWrapper` окна
   диалога).
4. Результат `CredentialManager.getCredential` переводится в событие:
    - `Event.PasskeyCredentialReceived(challengeId, authenticationResponseJson)` →
      `LoginWithPasskeyUseCase` → `POST /profile/passkeys/auth` →
      `AccountRepository.signInWithToken(token)` (валидация `GET /profile`, сохранение сессии и
      копии
      токена в Block Store, см. [block-store-session-restore.md](block-store-session-restore.md)),
      затем стандартные `syncLocalWatchesAfterLogin()` и `refreshHomeFeedAfterLogin()`;
    - `Event.PasskeyLoginCancelled` → тихо сбрасывает `isPasskeyLoading = false` без показа ошибки;
    - `Event.PasskeyLoginClientFailed(error)` → выставляет профильный `AccountUiError`.

### Создание ключа (`ProfileEditViewModel`)

1. `Event.CreatePasskeySelected` → поднимает `state.isPasskeyCreating = true`, вызывает
   `GetPasskeyCreationOptionsUseCase` (`GET /profile/passkeys/gen`) и шлёт
   `Effect.LaunchPasskeyCreation(requestJson)`.
2. `ProfileEditMobileScreen` вызывает `requestPasskeyCreation(context, requestJson)`.
3. Результат переводится в событие:
    - `Event.PasskeyCreatedOnDevice(registrationResponseJson)` → `RegisterPasskeyUseCase`
      (`POST /profile/passkeys`) → `Effect.Message(PASSKEY_CREATED)`;
    - `Event.PasskeyCreationCancelled` → тихо сбрасывает `isPasskeyCreating = false`;
    - `Event.PasskeyCreationClientFailed(error)` → тост с причиной отказа.

### Маппинг ошибок Credential Manager

| Исключение `androidx.credentials`                                               | Итог в клиенте                           | Поведение в UI                                            |
|---------------------------------------------------------------------------------|------------------------------------------|-----------------------------------------------------------|
| `GetCredentialCancellationException` / `CreateCredentialCancellationException`  | `PasskeyCredentialOutcome.Cancelled`     | Спиннер гаснет без сообщения об ошибке                    |
| `NoCredentialException` (при входе)                                             | `PasskeyClientError.NO_CREDENTIALS`      | «На этом устройстве не найден сохранённый ключ доступа…»  |
| `*PublicKeyCredentialDomException` с `InvalidStateError` (при создании)         | `PasskeyClientError.ALREADY_REGISTERED`  | «Ключ доступа для этого устройства уже добавлен»          |
| `*PublicKeyCredentialDomException` с `SecurityError`                            | `PasskeyClientError.ORIGIN_NOT_VERIFIED` | Сообщение об отсутствии привязки домена `assetlinks.json` |
| `*CredentialUnsupportedException` / `*CredentialProviderConfigurationException` | `PasskeyClientError.UNAVAILABLE`         | Сообщение о недоступности Play Services / блокировки      |
| Прочие ошибки                                                                   | `PasskeyClientError.FAILED`              | Общая ошибка входа или создания ключа                     |

Корутинный `CancellationException` не перехватывается как ошибка и пробрасывается дальше.

### Карта файлов

- **Domain** (`feature/account/domain/.../domain/account/`):
    - `model/PasskeyCreationOptions.kt`, `model/PasskeyLoginRequest.kt`,
      `model/PasskeyRegistrationException.kt`;
    - `repository/PasskeyRepository.kt`;
    - `usecase/GetPasskeyCreationOptionsUseCase.kt`, `usecase/RegisterPasskeyUseCase.kt`,
      `usecase/GetPasskeyLoginRequestUseCase.kt`, `usecase/LoginWithPasskeyUseCase.kt`.
- **Data** (`feature/account/data/.../data/account/`):
    - `dto/passkey/*` — DTO ручек Yani и WebAuthn JSON конвертов Credential Manager;
    - `utils/PasskeyBase64Utils.kt`, `utils/PasskeyAttestationUtils.kt`;
    - `mapper/YaniPasskeyMapper.kt`;
    - `network/YaniAccountApi.kt`, `repository/YaniPasskeyRepository.kt`, `di/AccountDataModule.kt`.
- **Presentation** (`feature/account/presentation/.../feature/account/`):
    - `account/model/PasskeyClientError.kt`, `account/model/PasskeyLoginPrepareResult.kt`,
      `account/model/AccountUiError.kt`;
    - `account/AccountState.kt`, `account/AccountViewModel.kt`, `account/AccountAnalytics.kt`,
      `account/handler/AccountAuthHandler.kt`, `account/handler/AccountSessionHandler.kt`;
    - `profileedit/ProfileEditState.kt`, `profileedit/ProfileEditViewModel.kt`,
      `profileedit/handler/ProfileEditHandler.kt`.
- **Mobile UI** (`feature/account/ui-mobile/.../feature/account/mobile/`):
    - `account/model/PasskeyCredentialOutcome.kt`, `account/utils/PasskeyCredentialClient.kt`;
    - `view/auth/AccountMobileLoginCard.kt`, `account/AccountMobileScreen.kt`,
      `chooser/view/MobileAccountAddForm.kt`;
    - `profileedit/view/ProfilePasskeySection.kt`, `profileedit/ProfileEditMobileScreen.kt`.

## Требование к серверу: Digital Asset Links (`assetlinks.json`)

Android Credential Manager проверяет связь между доменом `rp.id` и APK перед созданием и проверкой
любого Passkey. На домене из `rp.id` (для `api.yani.tv` — по адресу
`https://api.yani.tv/.well-known/assetlinks.json`, с `Content-Type: application/json` и HTTP 200 без
редиректов) должен отдаваться список привязанных пакетов с разрешением
`delegate_permission/common.get_login_creds`:

```json
[
  {
    "relation": [
      "delegate_permission/common.handle_all_urls",
      "delegate_permission/common.get_login_creds"
    ],
    "target": {
      "namespace": "android_app",
      "package_name": "su.afk.yummy.tv",
      "sha256_cert_fingerprints": [
        "<SHA-256 релизного ключа с двоеточиями>"
      ]
    }
  },
  {
    "relation": [
      "delegate_permission/common.handle_all_urls",
      "delegate_permission/common.get_login_creds"
    ],
    "target": {
      "namespace": "android_app",
      "package_name": "su.afk.yummy.tv.debug",
      "sha256_cert_fingerprints": [
        "<SHA-256 debug-ключа с двоеточиями>"
      ]
    }
  }
]
```

> В `app/build.gradle.kts` у `debug`-сборки задан `applicationIdSuffix = ".debug"`, а у
> `releaseDebug` — `".releasedebug"`. Чтобы тестировать Passkey в debug-сборке, в `assetlinks.json`
> должна быть запись и для debug-пакета с отпечатком debug-ключа. Без валидного `assetlinks.json`
> Credential Manager возвращает `SecurityError` (`PasskeyClientError.ORIGIN_NOT_VERIFIED`).

## Как проверить

### Unit-тесты

```bash
./gradlew \
  :feature:account:domain:test \
  :feature:account:data:testDebugUnitTest \
  :feature:account:presentation:testDebugUnitTest
```

Проверяют конвертацию Base64 → Base64URL, кодирование `user.id`, извлечение P-256 SPKI и `authData`
из CBOR `attestationObject`, все 4 сетевые ручки на `MockEngine` (`need_json: true`, ошибки и капчу)
и MVI-переходы в `AccountViewModel` / `ProfileEditViewModel`.

### На устройстве (после публикации `assetlinks.json`)

Нужен телефон или эмулятор с Android 9+, Google Play Services, настроенной блокировкой экрана и
включённым менеджером ключей (Google Password Manager или сторонний провайдер).

1. Войти по логину и паролю, открыть **Аккаунт → Редактировать профиль → Создать ключ доступа**,
   подтвердить биометрию/PIN — появляется тост «Ключ доступа добавлен».
2. Повторно нажать **Создать ключ доступа** на том же устройстве — тост «Ключ доступа для этого
   устройства уже добавлен» (`InvalidStateError`).
3. Выйти из аккаунта, на карточке входа нажать **Войти по ключу доступа**, выбрать сохранённый
   ключ —
   выполняется вход, подгружается профиль и статистика.
4. Нажать **Войти по ключу доступа** и закрыть системную шторку — спиннер исчезает без ошибки.
