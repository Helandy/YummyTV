package su.afk.yummy.tv.feature.main.handler

import kotlinx.coroutines.flow.first
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.featuretoggle.api.VersionSupportChecker
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.domain.account.model.totalUnreadCount
import su.afk.yummy.tv.domain.account.usecase.GetAccountSessionUseCase
import su.afk.yummy.tv.domain.account.usecase.GetNotificationCountsUseCase
import su.afk.yummy.tv.domain.account.usecase.RefreshAccountUseCase
import su.afk.yummy.tv.domain.account.usecase.RestoreAccountSessionUseCase
import su.afk.yummy.tv.domain.library.model.GuestLibraryTransferResult
import su.afk.yummy.tv.domain.library.model.GuestLibraryTransferSummary
import su.afk.yummy.tv.domain.library.usecase.GetGuestLibrarySummaryUseCase
import su.afk.yummy.tv.domain.library.usecase.SyncRemoteLibraryUseCase
import su.afk.yummy.tv.domain.library.usecase.TransferGuestLibraryToAccountUseCase
import su.afk.yummy.tv.domain.update.usecase.CheckAppUpdateUseCase
import su.afk.yummy.tv.feature.main.utils.firstOrZero
import kotlin.time.Duration.Companion.hours

/** Checks for app updates and refreshes the account session. */
internal class MainSideEffectsHandler(
    private val checkAppUpdate: CheckAppUpdateUseCase,
    private val versionSupportChecker: VersionSupportChecker,
    private val getAccountSession: GetAccountSessionUseCase,
    private val refreshAccount: RefreshAccountUseCase,
    private val restoreAccountSession: RestoreAccountSessionUseCase,
    private val settingsStore: SettingsStore,
    private val syncRemoteLibrary: SyncRemoteLibraryUseCase,
    private val getNotificationCounts: GetNotificationCountsUseCase,
    private val getGuestLibrarySummary: GetGuestLibrarySummaryUseCase? = null,
    private val transferGuestLibrary: TransferGuestLibraryToAccountUseCase? = null,
) {
    suspend fun checkForUpdates(): MainUpdateCheckResult =
        runSuspendCatching {
            val isCurrentVersionSupported = versionSupportChecker.isCurrentVersionSupported()
            val release = checkAppUpdate(
                includePrerelease = settingsStore.betaUpdatesEnabled.first(),
                required = !isCurrentVersionSupported,
                manual = false,
            ) ?: return@runSuspendCatching MainUpdateCheckResult.NotAvailable
            MainUpdateCheckResult.Available(
                version = release.version,
                apkUrl = release.apkUrl,
                changelog = release.changelog,
                required = !isCurrentVersionSupported,
                updatesCount = release.updatesCount,
                isPrerelease = release.isPrerelease,
            )
        }.getOrDefault(MainUpdateCheckResult.NotAvailable)

    suspend fun restoreAccountIfMissing() {
        runSuspendCatching { restoreAccountSession() }
    }

    suspend fun refreshAccountIfStale(maxAge: kotlin.time.Duration = FORTY_EIGHT_HOURS) {
        if (!getAccountSession().isAuthorized) return
        val refreshedAt = settingsStore.yaniTokenRefreshAt.firstOrZero()
        val ageMs = kotlin.time.Clock.System.now().toEpochMilliseconds() - refreshedAt
        if (ageMs < 0L || ageMs > maxAge.inWholeMilliseconds) {
            runSuspendCatching { refreshAccount() }
        }
    }

    /**
     * Подтягивает списки пользователя в локальную библиотеку, чтобы карточки в топе и поиске
     * подписывались статусом, даже если экран библиотеки ни разу не открывали (на ТВ — обычное дело).
     */
    suspend fun syncLibrary(userId: Int) {
        runSuspendCatching { syncRemoteLibrary(userId) }
    }

    /**
     * Обновляет сохранённый счётчик непрочитанных уведомлений при входе в приложение, чтобы бейдж
     * в меню не ждал открытия профиля (на ТВ — обычное дело).
     */
    suspend fun refreshUnreadNotifications() {
        runSuspendCatching {
            settingsStore.setYaniUnreadNotificationsCount(getNotificationCounts().totalUnreadCount())
        }
    }

    /** Возвращает сводку гостевых данных, если для [userId] диалог переноса ещё не обрабатывался. */
    suspend fun loadGuestTransferPrompt(userId: Int): GuestLibraryTransferSummary? {
        val summaryUseCase = getGuestLibrarySummary ?: return null
        if (userId <= 0) return null
        return runSuspendCatching {
            if (settingsStore.isGuestLibraryTransferHandled(userId)) return@runSuspendCatching null
            summaryUseCase().takeIf(GuestLibraryTransferSummary::hasAnyData)
        }.getOrNull()
    }

    /** Возвращает сводку гостевых данных для ручного запуска (игнорирует флаг `handled`). */
    suspend fun loadGuestTransferPromptManual(): GuestLibraryTransferSummary? {
        val summaryUseCase = getGuestLibrarySummary ?: return null
        return runSuspendCatching {
            summaryUseCase().takeIf(GuestLibraryTransferSummary::hasAnyData)
        }.getOrNull()
    }

    /** Возвращает `true`, если перенос для [userId] был прерван (например, ОС убила процесс) и его нужно продолжить. */
    suspend fun shouldResumeGuestTransfer(userId: Int): Boolean {
        if (userId <= 0) return false
        return runSuspendCatching {
            settingsStore.isGuestLibraryTransferInProgress(userId)
        }.getOrDefault(false)
    }

    /** Дополняет библиотеку, прогресс и «Посмотреть позже» аккаунта [userId] данными гостя. */
    suspend fun transferGuestData(
        userId: Int,
        onProgress: suspend (processed: Int, total: Int) -> Unit = { _, _ -> },
    ): Result<GuestLibraryTransferResult> {
        val transferUseCase = transferGuestLibrary
            ?: return Result.success(GuestLibraryTransferResult())
        return runSuspendCatching { transferUseCase(userId, onProgress) }
    }

    /** Сохраняет флаг активного переноса для автопродолжения после возможного убийства процесса. */
    suspend fun setGuestTransferInProgress(userId: Int, inProgress: Boolean) {
        if (userId <= 0) return
        runSuspendCatching { settingsStore.setGuestLibraryTransferInProgress(userId, inProgress) }
    }

    /** Помечает предложение переноса гостевых данных обработанным для [userId]. */
    suspend fun markGuestTransferHandled(userId: Int) {
        if (userId <= 0) return
        runSuspendCatching {
            settingsStore.setGuestLibraryTransferInProgress(userId, false)
            settingsStore.setGuestLibraryTransferHandled(userId, true)
        }
    }

    private companion object {
        val FORTY_EIGHT_HOURS = 48.hours
    }
}

/** Outcome of checking GitHub for a newer or non-EOL-supported app version. */
internal sealed interface MainUpdateCheckResult {
    data class Available(
        val version: String,
        val apkUrl: String,
        val changelog: String,
        val required: Boolean,
        val updatesCount: Int,
        val isPrerelease: Boolean,
    ) : MainUpdateCheckResult

    data object NotAvailable : MainUpdateCheckResult
}
