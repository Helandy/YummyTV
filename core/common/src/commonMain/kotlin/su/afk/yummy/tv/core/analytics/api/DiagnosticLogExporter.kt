package su.afk.yummy.tv.core.analytics.api

/** Экспорт собранных диагностических логов для отправки или сохранения в файл. */
interface DiagnosticLogExporter {
    /** Готовит файл дампа и возвращает путь/URI для отправки. */
    suspend fun prepareSharePath(): String

    /** Сохраняет дамп логов в пользовательское хранилище и возвращает путь к файлу. */
    suspend fun saveToDocuments(): String
}
