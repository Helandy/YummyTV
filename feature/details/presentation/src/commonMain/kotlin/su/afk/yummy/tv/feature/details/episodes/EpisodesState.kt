package su.afk.yummy.tv.feature.details.episodes

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.PersistentSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf
import su.afk.yummy.tv.core.model.anime.AnimeEpisodeInfo
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.core.model.anime.EpisodeFlags
import su.afk.yummy.tv.core.mvi.UiEffect
import su.afk.yummy.tv.core.mvi.UiEvent
import su.afk.yummy.tv.core.mvi.UiState
import su.afk.yummy.tv.feature.details.details.model.BalancerPickerState
import su.afk.yummy.tv.feature.details.details.model.VideosUiState
import su.afk.yummy.tv.feature.details.episodes.dubbings.EpisodeDubbingsState
import su.afk.yummy.tv.feature.details.episodes.model.EpisodeRange
import su.afk.yummy.tv.feature.details.episodes.model.EpisodeWatchFilter
import su.afk.yummy.tv.feature.details.model.DetailsWatchProgressIndex
import su.afk.yummy.tv.feature.details.model.DownloadedEpisodeAction

class EpisodesState {
    @Immutable
    data class State(
        /** Тайтл экрана: нужен для общего ключа превью серии. */
        val animeId: Int = 0,
        val title: String = "",
        val scrollTarget: String? = null,
        val videosState: VideosUiState = VideosUiState.Loading,
        val watchProgress: DetailsWatchProgressIndex = DetailsWatchProgressIndex.Empty,
        val pendingBalancerSelection: BalancerPickerState? = null,
        val pendingEpisodeDubbingSelection: EpisodeDubbingSelection? = null,
        val downloadStatuses: ImmutableMap<String, EpisodeDownloadUiState> = persistentMapOf(),
        val resolvingDownloadKeys: PersistentSet<String> = persistentSetOf(),
        val pendingDownloadDubbingSelection: EpisodeDownloadDubbingSelection? = null,
        val pendingDownloadBalancerSelection: EpisodeDownloadBalancerSelection? = null,
        val pendingDownloadQualitySelection: EpisodeDownloadQualitySelection? = null,
        val pendingDownloadedEpisodeAction: DownloadedEpisodeAction? = null,
        /** Открытое меню действий над серией (долгое нажатие по карточке). */
        val pendingEpisodeAction: EpisodeAction? = null,
        /** Отложенные серии этого тайтла — нормализованные номера (episodeGroupKey). */
        val watchLaterEpisodes: PersistentSet<String> = persistentSetOf(),
        /** Названия и описания серий из YummyTV API по номеру серии. */
        val episodeInfo: ImmutableMap<String, AnimeEpisodeInfo> = persistentMapOf(),
        /** Пометки филлер/рекап по номеру серии (ключ — episodeGroupKey); пусто, если выключено в настройках. */
        val episodeFlags: ImmutableMap<String, EpisodeFlags> = persistentMapOf(),
        /** Серии с раскрытым описанием (мобильная карточка). */
        val expandedEpisodeDescriptions: PersistentSet<String> = persistentSetOf(),
        /** Видео, сгруппированные по серии и отсортированные по номеру. */
        val episodeGroups: ImmutableList<EpisodeGroup> = persistentListOf(),
        /** Выбранный фильтр по статусу просмотра. */
        val watchFilter: EpisodeWatchFilter = EpisodeWatchFilter.All,
        /** [episodeGroups] после применения [watchFilter]. */
        val visibleEpisodeGroups: ImmutableList<EpisodeGroup> = persistentListOf(),
        /** Диапазоны серий для быстрого перехода; пусто, если видимых серий не больше порога. */
        val episodeRanges: ImmutableList<EpisodeRange> = persistentListOf(),
        /** Озвучка с наибольшим числом просмотров среди kodik-источников. */
        val bestDubbing: String = "",
        /** Приоритетный статус загрузки на серию: busy > paused > downloaded > failed. */
        val resolvedDownloadStatuses: ImmutableMap<String, EpisodeDownloadUiState?> = persistentMapOf(),
        /** Временные ошибки подготовки/постановки скачивания по нормализованному номеру серии (episodeGroupKey). */
        val downloadErrors: ImmutableMap<String, String> = persistentMapOf(),
        /** Системный запрос разрешения на уведомления уже показывали хотя бы раз. */
        val notificationPermissionRequested: Boolean = false,
    ) : UiState

    @Immutable
    data class EpisodeGroup(
        val episode: String,
        val videos: ImmutableList<AnimeVideo>,
    )

    @Immutable
    data class EpisodeAction(
        val episode: String,
        val videos: ImmutableList<AnimeVideo>,
        /** Текущий статус серии — от него зависит направление действия. */
        val isWatched: Boolean,
        /** Есть хоть какой-то прогресс (в том числе неполный) — его можно сбросить. */
        val hasProgress: Boolean,
        /** Серия уже отложена — от этого зависит направление действия. */
        val isInWatchLater: Boolean,
    )

    @Immutable
    data class EpisodeDubbingSelection(
        val episode: String,
        val options: ImmutableList<EpisodeDubbingOption>,
        val episodeTitle: String? = null,
    )

    data class EpisodeDubbingOption(
        val video: AnimeVideo,
        val item: EpisodeDubbingsState.DubbingItem,
    )

    @Immutable
    data class EpisodeDownloadDubbingSelection(
        val episode: String,
        val options: ImmutableList<EpisodeDownloadDubbingOption>,
        val hasAlternativeDubbings: Boolean = false,
    )

    @Immutable
    data class EpisodeDownloadDubbingOption(
        val videos: ImmutableList<AnimeVideo>,
        val title: String,
        val subtitle: String?,
        val status: EpisodeDownloadUiState?,
        val resolving: Boolean,
        /** Просмотры озвучки по всему тайтлу — как в пикере запуска. */
        val views: Int = 0,
        /** Число серий озвучки по всему тайтлу. */
        val episodeCount: Int = 0,
    )

    @Immutable
    data class EpisodeDownloadBalancerSelection(
        val episode: String,
        val dubbing: String,
        val options: ImmutableList<EpisodeDownloadBalancerOption>,
    )

    data class EpisodeDownloadBalancerOption(
        val video: AnimeVideo,
        val title: String,
        val subtitle: String?,
        val status: EpisodeDownloadUiState?,
        val resolving: Boolean,
    )

    @Immutable
    data class EpisodeDownloadQualitySelection(
        val videoId: Int,
        val episode: String,
        val options: ImmutableList<EpisodeDownloadQualityOption>,
        /** «Озвучка • Плеер», если источник взят из пресета; `null` — выбран вручную. */
        val presetLabel: String? = null,
    )

    data class EpisodeDownloadQualityOption(
        val label: String,
        val url: String,
    )

    enum class EpisodeDownloadUiStatus {
        Queued,
        Downloading,
        Paused,
        Downloaded,
        Failed,
    }

    data class EpisodeDownloadUiState(
        val downloadId: Long,
        val dubbing: String,
        val playerName: String,
        val qualityLabel: String,
        val bytesDownloaded: Long,
        val status: EpisodeDownloadUiStatus,
        val progress: Float,
        val errorMessage: String?,
    )

    /** Пользовательские действия на экране эпизодов. */
    sealed interface Event : UiEvent {
        data class PlaySelected(val video: AnimeVideo) : Event
        data class ToggleWatched(val videos: List<AnimeVideo>) : Event
        data class ToggleLater(val videos: List<AnimeVideo>) : Event
        data class ToggleWatchedThrough(val videos: List<AnimeVideo>) : Event
        data class DubbingsSelected(val episode: String) : Event

        /** Показан системный запрос разрешения на уведомления: запоминаем это. */
        data object NotificationPermissionRequested : Event

        /** Пользователь нажал кнопку возврата. */
        data object BackSelected : Event

        /** Пользователь запросил повторную загрузку списка серий. */
        data object RetryVideosSelected : Event

        /** Пользователь свернул или раскрыл описание серии. */
        data class EpisodeDescriptionToggled(val episode: String) : Event

        /** Пользователь выбрал фильтр серий по статусу просмотра. */
        data class WatchFilterSelected(val filter: EpisodeWatchFilter) : Event

        /** Пользователь выбрал серию из списка. */
        data class EpisodeSelected(val video: AnimeVideo) : Event

        /** Пользователь выбрал озвучку в диалоге выбора озвучки. */
        data class EpisodeDubbingSelected(val video: AnimeVideo) : Event

        /** Пользователь закрыл диалог выбора озвучки. */
        data object EpisodeDubbingPickerDismissed : Event

        /** Пользователь поставил или снял звезду озвучки. */
        data class DubbingStarToggled(val name: String) : Event

        /** Пользователь поставил или снял звезду балансера. */
        data class BalancerStarToggled(val playerName: String) : Event

        /** Пользователь нажал скачивание серии. */
        data class EpisodeDownloadSelected(val videos: List<AnimeVideo>) : Event

        /** Пользователь нажал галочку у скачанной серии. */
        data class DownloadedEpisodeSelected(
            val videos: List<AnimeVideo>,
            val download: EpisodeDownloadUiState,
        ) : Event

        /** Пользователь выбрал воспроизведение скачанной серии. */
        data object PlayDownloadedEpisodeSelected : Event

        /** Пользователь выбрал перекачивание серии с другой озвучкой. */
        data object RedownloadDubbingSelected : Event

        /** Скачать ещё одну копию, сохранив готовый файл. */
        data object DownloadAnotherCopySelected : Event

        /** Пользователь удалил скачанную серию из панели действий. */
        data object DeleteDownloadedEpisodeSelected : Event

        /** Пользователь закрыл действия со скачанной серией. */
        data object DownloadedEpisodeActionDismissed : Event

        /** Пользователь выбрал озвучку для скачивания. */
        data class DownloadDubbingSelected(val videos: List<AnimeVideo>) : Event

        /** Пользователь закрыл выбор озвучки для скачивания. */
        data object DownloadDubbingPickerDismissed : Event

        /** Пользователь выбрал балансер для скачивания. */
        data class DownloadBalancerSelected(
            val video: AnimeVideo,
            /** Запомнить озвучку и плеер как пресет, чтобы не выбирать их в следующий раз. */
            val rememberAsPreset: Boolean = false,
        ) : Event

        /** Пользователь сбросил пресет в шторке качества и хочет выбрать источник заново. */
        data object DownloadPresetResetSelected : Event

        /** Пользователь закрыл выбор балансера для скачивания. */
        data object DownloadBalancerPickerDismissed : Event

        /** Пользователь выбрал качество скачивания. */
        data class DownloadQualitySelected(val option: EpisodeDownloadQualityOption) : Event

        /** Пользователь закрыл выбор качества скачивания. */
        data object DownloadQualityPickerDismissed : Event

        /** Пользователь закрыл выбор балансера. */
        data object BalancerPickerDismissed : Event

        /** Пользователь нажал иконку хранилища у скачиваемой серии, чтобы перейти в загрузки. */
        data object OpenDownloadsScreenSelected : Event

        /** Пользователь закрыл текст ошибки скачивания под карточкой серии. */
        data class DownloadErrorDismissed(val episode: String) : Event

        /** Пользователь вызвал меню действий над серией долгим нажатием. */
        data class EpisodeActionsRequested(val videos: List<AnimeVideo>) : Event

        /** Пользователь переключил отметку "просмотрено" у серии. */
        data object EpisodeWatchedToggled : Event

        /** Пользователь сбросил отметку/прогресс у серии, даже не досмотренной до конца. */
        data object EpisodeWatchedCleared : Event

        /**
         * Пользователь отметил просмотренными ([watched] = true) или снял отметку ([watched] = false)
         * у выбранной серии и всех предыдущих.
         */
        data class EpisodesWatchedUpToChanged(val watched: Boolean) : Event

        /** Пользователь отложил серию или снял пометку. */
        data object EpisodeWatchLaterToggled : Event

        /** Пользователь закрыл меню действий над серией. */
        data object EpisodeActionsDismissed : Event

        /** Пользователь подтвердил видео для запуска после выбора балансера. */
        data class BalancerConfirmed(val video: AnimeVideo) : Event
    }

    sealed interface Effect : UiEffect {
        data class ShowToast(val message: String) : Effect
    }
}
