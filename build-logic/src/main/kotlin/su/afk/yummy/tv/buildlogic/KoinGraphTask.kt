package su.afk.yummy.tv.buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.CacheableTask

/** Генерирует статические ссылки на модули, чтобы сборки без отдельных источников не требовали рефлексии. */
@CacheableTask
abstract class KoinGraphTask : DefaultTask() {
    @get:Input abstract val modules: ListProperty<String>
    @get:OutputDirectory abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun generate() {
        val file = outputDirectory.get().file("ApplicationModules.kt").asFile
        file.parentFile.mkdirs()
        file.writeText(buildString {
            appendLine("package su.afk.yummy.tv.android")
            appendLine("internal fun applicationModules() = listOf(")
            modules.get().forEach { appendLine("    $it,") }
            appendLine(")")
        })
    }
}
