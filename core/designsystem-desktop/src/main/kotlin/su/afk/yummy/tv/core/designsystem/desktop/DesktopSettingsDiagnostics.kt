package su.afk.yummy.tv.core.designsystem.desktop

/** Платформенные операции диагностики и очистки локальных кэшей БД для экрана настроек Desktop. */
interface DesktopSettingsDiagnostics {
    suspend fun saveLog(path: String)
    suspend fun shareDiagnostics()
    suspend fun purgeStorageCaches()
}
