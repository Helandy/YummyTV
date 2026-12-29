package su.afk.yummy.tv.feature.main

import su.afk.yummy.tv.core.model.anime.CardListStatus
import su.afk.yummy.tv.core.model.seasonal.SeasonalTheme
import su.afk.yummy.tv.core.model.settings.AppTheme
import su.afk.yummy.tv.core.model.settings.BackgroundStyle
import su.afk.yummy.tv.core.model.settings.MobileNavigationBarStyle
import su.afk.yummy.tv.core.model.settings.NavTransitionStyle
import su.afk.yummy.tv.core.model.settings.PosterCardSize
import su.afk.yummy.tv.core.mvi.UiEffect
import su.afk.yummy.tv.core.mvi.UiEvent
import su.afk.yummy.tv.core.mvi.UiState
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.feature.main.model.GuestLibraryTransferPromptUi

class MainState {

    data class State(
        val appTheme: AppTheme = AppTheme.WARM_AMBER,
        val backgroundStyle: BackgroundStyle = BackgroundStyle.DARK,
        val navTransitionStyle: NavTransitionStyle = NavTransitionStyle.FADE_SCALE,
        val mobileNavigationBarStyle: MobileNavigationBarStyle = MobileNavigationBarStyle.STANDARD,
        val seasonalDecorationsEnabled: Boolean = true,
        val seasonalThemeOverride: SeasonalTheme? = null,
        /** Праздничная тема, включившаяся автоматически, о которой пользователю ещё не сообщили. */
        val seasonalPrompt: SeasonalTheme? = null,
        /** Автосоздание приложения упёрлось в лимит и ни один существующий токен не удалось получить. */
        val showYaniAppLimitDialog: Boolean = false,
        /** Спустя 2 дня на дефолтном токене без входа предлагаем пользователю авторизоваться. */
        val showGuestAuthPrompt: Boolean = false,
        /** После входа предлагаем дополнить аккаунт локальными гостевыми данными. */
        val guestLibraryTransferPrompt: GuestLibraryTransferPromptUi? = null,
        /** Тур по главным вкладкам ещё не пройден. */
        val showMainOnboardingTour: Boolean = false,
        /** Все пройденные туры онбординга (включая desktop.home / desktop.details). */
        val onboardingToursSeen: Set<String> = emptySet(),
        /** Запись логов приложения в файл включена. */
        val appLogRecordingEnabled: Boolean = false,
        val posterCardSize: PosterCardSize = PosterCardSize.STANDARD,
        val yaniNickname: String = "",
        val yaniAvatarUrl: String = "",
        val isYaniSignedIn: Boolean = false,
        val isYaniAuthResolved: Boolean = false,
        val unreadNotificationsCount: Int = 0,
        val isOnline: Boolean = true,
        /** yani недоступен, каталог и детали читаются из резервной копии YummyTV. */
        val isYaniMirrorActive: Boolean = false,
        /** Списки пользователя по animeId — для подписи карточек тайтлов. */
        val libraryListStatuses: Map<Int, CardListStatus> = emptyMap(),
        /** Оценки пользователя по animeId — чтобы в чужих списках показывать и свою. */
        val libraryUserRatings: Map<Int, Int> = emptyMap(),
    ) : UiState

    /** Пользовательские действия в корневом контейнере приложения. */
    sealed class Event : UiEvent {
        /**
         * Корневая вкладка выбрана в меню (боковое на TV, бар или рейка на мобильном).
         * [popToRootOnReselect] — сбросить стек вкладки при повторном выборе текущей.
         */
        data class RootSelected(val root: RootTab, val popToRootOnReselect: Boolean) : Event()

        /** Пользователь ответил на диалог о праздничном оформлении; [disable] — отключить его. */
        data class SeasonalPromptAnswered(val disable: Boolean) : Event()

        /** Приветственные слайды закрыты (пройдены или пропущены). */

        /** Тур по главным вкладкам завершён или пропущен. */
        data object OnboardingMainTourFinished : Event()

        /** Конкретный тур онбординга завершён или пропущен. */
        data class OnboardingTourFinished(val id: String) : Event()

        /** Пользователь закрыл диалог о достижении лимита приложений Yani. */
        data object YaniAppLimitDialogDismissed : Event()

        /** Пользователь согласился перейти к авторизации из диалога про лимит неавторизованных. */
        data object GuestAuthPromptSignInSelected : Event()

        /** Пользователь отложил предложение авторизоваться. */
        data object GuestAuthPromptDismissed : Event()

        /** Пользователь подтвердил перенос гостевой библиотеки, истории и «Посмотреть позже». */
        data object GuestLibraryTransferConfirmed : Event()

        /** Пользователь отказался от переноса гостевых данных для текущего аккаунта. */
        data object GuestLibraryTransferDismissed : Event()
    }

    sealed class Effect : UiEffect {
        /** Глобальный тост поверх экранов. Эффект, а не state: не всплывает повторно. */
        data class ShowToast(val message: String) : Effect()
    }
}
