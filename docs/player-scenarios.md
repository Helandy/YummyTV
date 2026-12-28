# Плеер: сценарии переключения и конца серии

Сводка всех сценариев поведения плеера (ТВ, Android-мобилка, iOS) при нажатии «Следующая серия» и при досмотре серии до конца. Общая логика живёт в `PlayerEndFlowState` и `PlayerEpisodeEndController` (`:feature:player:ui-common`), а определение доступности серий и финального действия — в `PlayerPlaybackUiStateMapper` и `PlayerFinalEpisodeActionHandler` (`:feature:player:presentation`).

## Ключевые признаки состояния (`PlayerPlaybackUiState`)

| Поле | Откуда берётся | Смысл |
|---|---|---|
| `hasNextEpisode` | `selection.episodeIndex < activeEpisodes.lastIndex` | В текущей озвучке на текущем балансере есть следующая серия. |
| `nextEpisodeDubbing` | `nextEpisodeOtherDubbingSource(state)` (только когда `hasNextEpisode == false`) | В текущей озвучке серии закончились, но серия N+1 есть в другой озвучке или на другом балансере. |
| `finalEpisodeAction` | `PlayerFinalEpisodeActionHandler.resolve(animeId)` при `isFinalAvailableEpisode && animeId > 0`, иначе `None` | Что предложить после последней доступной серии тайтла: `RateTitle` (тайтл завершён), `ManageSubscriptions` (онгоинг + пользователь авторизован), `None` (онгоинг для гостя, ошибка загрузки деталей, `animeId <= 0`), `Loading` (ещё грузится). |
| `isDownloaded` | `isOfflinePlayback && !isLocalFile` | Воспроизведение из локальной загрузки приложения. |

## Кнопка «Следующая серия» (`SkipNext`) в контролах

Кнопка «Следующая серия» **всегда отображается** на ТВ и мобилке (в том числе на последней серии), но выбирает подходящий сценарий через `PlayerEpisodeEndController.requestNextEpisodeFromControls()`:

| Сценарий | Состояние | Что происходит |
|---|---|---|
| Обычная серия (онлайн) | `hasNextEpisode == true` | Отправляется `NextEpisode(Controls)`, плеер переключается на следующую серию в текущей озвучке. |
| Скачанные серии (есть следующая скачанная) | `isDownloaded == true`, `hasNextEpisode == true` | Отправляется `NextEpisode(Controls)` → `PlayerViewModel.applySourceSelection` вызывает `switchDownloadedEpisode`, поток переключается на следующую локальную серию без сети. |
| Серия N+1 есть только в другой озвучке / на другом балансере | `hasNextEpisode == false`, `nextEpisodeDubbing != null` | Отправляется `NextEpisode(Controls)` → `ShowNextEpisodeUnavailable(options = [...])` → диалог выбора источника/озвучки. |
| Последняя доступная серия завершённого тайтла | `hasNextEpisode == false`, `nextEpisodeDubbing == null`, `finalEpisodeAction == RateTitle` | Сразу открывается диалог **«Оценить сериал?»** (`finalEpisodeActionPrompt`), без «Серии N+1 нет ни на одном плеере». |
| Последняя доступная серия онгоинга (авторизованный пользователь) | `hasNextEpisode == false`, `nextEpisodeDubbing == null`, `finalEpisodeAction == ManageSubscriptions` | Сразу открывается диалог управления подписками на озвучку (`finalEpisodeActionPrompt`). |
| Последняя доступная серия онгоинга (гость) или ошибка деталей | `hasNextEpisode == false`, `nextEpisodeDubbing == null`, `finalEpisodeAction == None` | Отправляется `NextEpisode(Controls)` → `ShowNextEpisodeUnavailable(options = empty)` → диалог «Серии N+1 нет ни на одном плеере». |
| Локальный видеофайл извне (`isLocalFile == true`, `animeId == 0`) | `hasNextEpisode == false`, `nextEpisodeDubbing == null`, `finalEpisodeAction == None` | То же: `ShowNextEpisodeUnavailable(options = empty)`, на финальные действия тайтла не уходит. |

## Досмотр серии до конца (`onEpisodeEnd`)

Единая точка входа в `PlayerEndFlowState.onEpisodeEnd()` (вызывается по `STATE_ENDED`, перемотке в конец или детекту позиции):

1. Всегда однократно репортит завершение серии (`PlayerCompletionTracker.onEpisodeEnd` → `EpisodeCompleted` + сохранение прогресса).
2. Если `suppressPrompts == true` (уход с экрана, PiP) — промпты не открываются.
3. Если `hasNextEpisode == true`:
   - если пользователь ранее не отклонил промпт на этой серии — показывается промпт следующей серии (с автоотсчётом при включённом автовоспроизведении или без него);
   - кнопка «Смотреть следующую» вызывает `playNextEpisode()` (`NextEpisode(EndPrompt)`).
4. Иначе если `nextEpisodeDubbing != null`:
   - возвращается `SourcesRequested` → отправляется `NextEpisode(EpisodeEnd)` → `ShowNextEpisodeUnavailable` со списком доступных озвучек/балансеров.
5. Иначе если `finalEpisodeAction` равен `RateTitle` или `ManageSubscriptions`:
   - открывается `finalEpisodeActionPrompt` («Оценить сериал?» или «Управлять подписками» + «Смотреть снова» + «Выйти»).
6. Иначе (`None` / `Loading`):
   - промпт не открывается.

## Обработка эффекта `ShowNextEpisodeUnavailable`

Метод `PlayerEndFlowState.onNextEpisodeUnavailable(info, playback)` используется на всех трёх платформах (ТВ, Android-мобилка, iOS):

- `info.options.isNotEmpty()` → показывается диалог выбора другого источника/озвучки (`nextEpisodeUnavailable`).
- `info.options.isEmpty()` и `playback.finalEpisodeAction` равен `RateTitle` или `ManageSubscriptions` → вместо пустого сообщения «Серии N+1 нет» открывается `finalEpisodeActionPrompt`.
- `info.options.isEmpty()` и `finalEpisodeAction` равен `None` / `Loading` → показывается `nextEpisodeUnavailable` («Серии N+1 нет ни на одном плеере»).

## Покрытие тестами

- `PlayerEndFlowTest` (`:feature:player:ui-common-android`) — все ветки `requestNextEpisodeFromControls`, `onNextEpisodeUnavailable` и `onEpisodeEnd` (включая скачанные серии, смену озвучки, финальные действия и отсутствие действия).
- `PlayerViewModelTest` (`:feature:player:presentation`) — эмиссия `ShowNextEpisodeUnavailable` для `Controls` / `EpisodeEnd` и выбор источника `NextEpisodeSourceSelected`.
- `PlayerFinalEpisodeActionHandlerTest` (`:feature:player:presentation`) — резолв `RateTitle`, `ManageSubscriptions` и `None`.
