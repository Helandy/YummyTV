# Общий код мобильного и ТВ-интерфейса

В одном APK собраны оба интерфейса: модули `ui-mobile` и `ui-tv` каждой фичи компилируются в одно
приложение и используют одну тему, один `NavigationManager` и общие `presentation`-модули.
Структура модулей — [architecture.md](architecture.md), правила файлов — `AGENTS.md`. Описано только
то, что есть в коде.

## Что общее и что раздельное

| Общее                                                    | Раздельное                                                                 |
|----------------------------------------------------------|----------------------------------------------------------------------------|
| `presentation`: ViewModel, `State`, handler'ы, UI-модели | `ui-mobile` / `ui-tv`: экраны (`XxxMobileScreen` / `XxxTvScreen`) и `view` |
| Тема `YummyTvTheme` (Material3)                          | Регистраторы навигации (`IMobile*Entry`, `ITv*Entry`)                      |
| `NavigationManager`, `RootTab`, стеки                    | Графы `MobileMainGraph` / `TvMainGraph`                                    |
| `core:designsystem`: компоненты, locals                  | `core:designsystem/mobile/`, `core:designsystem/tv/`                       |

`TvNavigationHolder` и `MobileNavigationHolder` в `feature:main` собирают регистраторы своей
платформы; общий стек может содержать ключ, зарегистрированный только в другой платформе
(fallback в `AppNavHost` вызывает `back()`), см. [navigation.md](navigation.md).

## Пространства имён

Корень пакета каждой фичи — `su.afk.yummy.tv.feature.<фича>`. В Android-модулях `namespace` совпадает с корнем пакета UI.

| Модуль | Пакет UI на примере `account` |
|---|---|
| `ui-mobile` | `su.afk.yummy.tv.feature.account.ui.mobile` |
| `ui-tv` | `su.afk.yummy.tv.feature.account.ui.tv` |
| `ui-common-android` | `su.afk.yummy.tv.feature.account.ui.common.android` |
| `ui-desktop` | `su.afk.yummy.tv.feature.account.ui.desktop` |

Внутри пакета UI находятся экраны и подпакеты `view`, `di`, `navigator` и другие по необходимости.
Общие для Mobile и TV компоненты размещаются в `ui-common-android`, если такой модуль есть у фичи.

Пакеты Kotlin-файлов `ui-mobile` и `ui-tv` в `feature/*` не пересекаются. Парные компоненты
называются с префиксом платформы: `ReviewMobileCard` и `ReviewTvCard`.

## Строковые ресурсы

Все строки живут в `presentation`-модуле фичи (`feature/<фича>/presentation/src/main/res/values{,-ru,-uk}/strings.xml`).
У `ui-mobile` и `ui-tv` нет своих `res` и своего `R`: экраны импортируют `su.afk.yummy.tv.feature.<фича>.presentation.R`
(`videodownload`, `watchlater` — без дефиса) и читают строки через `stringResource`.

Правила:

- строка, одинаковая на обеих платформах, хранится один раз под нейтральным именем (без `mobile`/`tv` в id);
- платформенный текст (подсказки про пульт, вход с телефона и т. п.) — отдельная строка: у ТВ суффикс `_tv`
  (`comments_input_hint` / `comments_input_hint_tv`);
- один и тот же id не объявляется в двух модулях, а одноимённые id с разным текстом недопустимы:
  в APK побеждает один из них, и платформа показывает чужой текст;
- строки не попадают в ViewModel и `State`: туда идут `@StringRes`, enum или `UiText`.
  Для ошибок загрузки — `UiText` из `core:model` (`Plain`, `Res`, `Failure`): ViewModel пишет
  `error = e.userText(UiText.Res(R.string.xxx_load_error))`, а экран разрешает его при отрисовке
  через `UiText.asString()` из `core:designsystem` (иначе строка замораживается на языке момента
  ошибки: ViewModel переживает смену локали). Исключение — тосты в `Effect`, они показываются сразу.

## Тема

`YummyTvTheme(appTheme, backgroundStyle, isTelevision: Boolean? = null, content)`:

- одна Material3-тема (`MaterialTheme`), не `androidx.tv.material3`;
- `isTelevision` управляет типографикой; если не задан, берётся
  `uiMode and UI_MODE_TYPE_MASK == UI_MODE_TYPE_TELEVISION`;
- `appTheme` (по умолчанию `AppTheme.WARM_AMBER`; `AppTheme.DYNAMIC` при поддержке dynamic color) и
  `backgroundStyle` (`SYSTEM`, `LIGHT`, `DARK`).

`BaseScreen` используется в `ui-mobile` (45 файлов), в `ui-tv` вызовов нет.

## `core:designsystem`: общие компоненты

| Группа                   | Что                                                                                                                                         |
|--------------------------|---------------------------------------------------------------------------------------------------------------------------------------------|
| Состояния (мобилка)      | `mobile/state/MobileStateContent`, `MobileAppendError`                                                                                      |
| Состояния (ТВ)           | `tv/TvStateContent`, `TvStateMessage`, `TvAppendErrorFooter`, `TvLoadingFooter`, `TvLoadingScreen`                                          |
| Общие                    | `components/StateMessage`, `CachedAsyncImage`, `GlobalToastOverlay`, `OfflineBanner` (встраивается в вёрстку экрана: главная, каталог, детали, расписание на мобилке и главная на ТВ; оверлеем не рисуется), `RatingBadge`, `MarqueeTitleText`                     |
| Фокус ТВ                 | `focus/` ([tv-focus.md](tv-focus.md))                                                                                                       |
| Каркас мобильных экранов | `baseScreen/`: `BaseScreen`, `BaseBottomSheet`, `BaseBottomSheetCustom`, `ScreenNavigator` ([insets-and-sheets.md](insets-and-sheets.md))   |
| Мобильные блоки          | `mobile/`: `MobileSectionHeader`, `MobileMetaRow`, `MobileSwipeableTabsPager`, `bar/`, `cards/`                                             |
| Разрешения               | `permissions/LocalNetworkPermissions.kt`                                                                                                    |

## CompositionLocal

В `core:designsystem/locals/` объявлены `LocalIsOffline`, `LocalMainMenuFocusRequester`,
`LocalPosterCardSize`, `LocalPosterQuality`, `LocalPreferredContentFocusRequester`,
`LocalResolveKodikThumbnailUrl`.

| Local                                                                | Где задаётся                                                                              |
|----------------------------------------------------------------------|-------------------------------------------------------------------------------------------|
| `LocalPosterQuality`, `LocalPosterCardSize`, `LocalIsOffline`        | `MobileMainGraph` и `TvMainGraph` из состояния `MainState`                                |
| `LocalResolveKodikThumbnailUrl`                                      | `MobileMainGraph`: `resolveKodikThumbnailUrl::invoke` (`ResolveKodikThumbnailUrlUseCase`) |
| `LocalMainMenuFocusRequester`, `LocalPreferredContentFocusRequester` | `TvMainScaffold`                                                                          |
| `LocalMobileNavigationLayout` (`core/designsystem/mobile/bar`)       | `MobileMainScaffold`                                                                      |

`LocalPosterQuality` имеет значение по умолчанию `PosterQuality.STANDARD`.

## Стабильные коллекции в состоянии

`State` общий для обеих платформ; его коллекции — `kotlinx.collections.immutable`
([image-loading-and-memory.md](image-loading-and-memory.md)). Модели `domain`-модулей, которые нельзя
пометить `@Immutable` (чистый JVM без Compose), перечислены в `config/compose-stability.conf`,
который `configureComposeCompiler` добавляет в `stabilityConfigurationFiles` каждого Compose-модуля.
