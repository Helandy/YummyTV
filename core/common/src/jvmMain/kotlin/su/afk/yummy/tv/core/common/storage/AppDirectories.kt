package su.afk.yummy.tv.core.common.storage

import java.io.File

/**
 * Платформенные каталоги приложения для постоянного хранения и временного кэша файлов.
 *
 * @property filesDir Каталог постоянных файлов приложения.
 * @property cacheDir Каталог временного кэша приложения.
 */
data class AppDirectories(
    val filesDir: File,
    val cacheDir: File,
)
