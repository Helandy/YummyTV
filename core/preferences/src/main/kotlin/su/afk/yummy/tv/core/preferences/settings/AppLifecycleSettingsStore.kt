package su.afk.yummy.tv.core.preferences.settings

import kotlinx.coroutines.flow.Flow
import su.afk.yummy.tv.core.model.settings.BoostyPromptSnapshot
import su.afk.yummy.tv.core.model.settings.CommunityPromptSnapshot
import su.afk.yummy.tv.core.model.settings.SupportPromptSnapshot

/** Разовые/lifecycle-флаги приложения: watch-next, support-prompt, объявления, версия установки. */
interface AppLifecycleSettingsStore {

    val tvViewerPickerOnStart: Flow<Boolean>
    suspend fun setTvViewerPickerOnStart(enabled: Boolean)

    val watchNextEnabled: Flow<Boolean>

    /** Бета-канал: проверка обновлений учитывает и pre-release сборки. */
    val betaUpdatesEnabled: Flow<Boolean>

    /** Запись логов приложения в файл для «Поделиться логами»; по умолчанию выключена. */
    val appLogRecordingEnabled: Flow<Boolean>

    val supportPromptSnapshot: Flow<SupportPromptSnapshot>

    /** Окно приглашения в сообщество: время первого использования и отметка, что оно уже показано. */
    val communityPromptSnapshot: Flow<CommunityPromptSnapshot>

    /** Окно «Поддержать на Boosty»: реальное время установки приложения и отметка, что оно уже показано. */
    val boostyPromptSnapshot: Flow<BoostyPromptSnapshot>

    /** Идентификатор последнего объявления, которое пользователь закрыл кнопкой ОК. */
    val lastSeenAnnouncementId: Flow<String>

    /** Запрашивалось ли уже разрешение на уведомления через гейт (чтобы не спрашивать повторно). */
    val notificationPermissionRequested: Flow<Boolean>

    /** Показывали ли уже приглашение включить пуши о новых сериях при добавлении в «Смотрю». */
    val episodePushPromptShown: Flow<Boolean>

    /** Отвечал ли пользователь на предложение добавить preview-канал на главный экран ТВ. */
    val previewChannelPromptAnswered: Flow<Boolean>

    /** Закрыл ли пользователь подсказку «листайте вниз — там доп. секции» на ТВ-деталях. */
    val detailsSectionsHintDismissed: Flow<Boolean>

    /** Открывал ли пользователь выбор озвучки удержанием «Продолжить». */
    val continueDubbingHintDismissed: Flow<Boolean>

    /** Идентификаторы уже пройденных спотлайт-туров онбординга. */
    val onboardingToursSeen: Flow<Set<String>>

    suspend fun setWatchNextEnabled(enabled: Boolean)
    suspend fun setBetaUpdatesEnabled(enabled: Boolean)
    suspend fun setAppLogRecordingEnabled(enabled: Boolean)
    suspend fun ensureSupportPromptInstallTimeInitialized()
    suspend fun dismissSupportPrompt()

    /** Фиксирует время первого использования, если оно ещё не записано; позже не перезаписывается. */
    suspend fun ensureCommunityPromptFirstUseInitialized()
    suspend fun dismissCommunityPrompt()

    /** Помечает окно Boosty как показанное, чтобы больше его не показывать. */
    suspend fun dismissBoostyPrompt()

    /** Помечает объявление [id] как просмотренное, чтобы больше его не показывать. */
    suspend fun markAnnouncementSeen(id: String)

    /** Помечает, что разрешение на уведомления уже запрашивалось. */
    suspend fun markNotificationPermissionRequested()

    /** Помечает, что приглашение включить пуши о новых сериях уже показывалось. */
    suspend fun markEpisodePushPromptShown()

    /** Помечает, что предложение добавить preview-канал уже показывалось и получило ответ. */
    suspend fun markPreviewChannelPromptAnswered()

    /** Помечает подсказку про секции на ТВ-деталях как закрытую навсегда. */
    suspend fun dismissDetailsSectionsHint()

    suspend fun dismissContinueDubbingHint()

    /** Помечает тур [tourId] как пройденный. */
    suspend fun markOnboardingTourSeen(tourId: String)

    /** Сбрасывает онбординг (туры и подсказку деталей), чтобы показать его заново. */
    suspend fun resetOnboarding()

    /** Returns `true` when [versionCode] differs from the previously started one. */
    suspend fun markStartedVersion(versionCode: Int): Boolean
}
