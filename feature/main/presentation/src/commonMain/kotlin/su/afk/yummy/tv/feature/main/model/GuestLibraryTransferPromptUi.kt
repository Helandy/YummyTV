package su.afk.yummy.tv.feature.main.model

/** Состояние диалога переноса локальных гостевых данных в авторизованный аккаунт. */
data class GuestLibraryTransferPromptUi(
    val userId: Int,
    val libraryCount: Int,
    val continueWatchingCount: Int,
    val watchLaterCount: Int,
    val isTransferring: Boolean = false,
    val processedCount: Int = 0,
    val totalCount: Int = 0,
    val errorMessage: String? = null,
    /** Диалог открыт вручную из Настроек — должен показываться сразу поверх текущего экрана. */
    val isManualRequest: Boolean = false,
)
