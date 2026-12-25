package su.afk.yummy.tv.buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction

/** Генерирует статические ссылки на модули, чтобы сборки без отдельных источников не требовали рефлексии. */
@CacheableTask
abstract class KoinGraphTask : DefaultTask() {
    @get:Input
    val packageName = project.objects.property(String::class.java).convention("su.afk.yummy.tv.android")

    @get:Input
    abstract val modules: ListProperty<String>

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun generate() {
        val file = outputDirectory.get().file("ApplicationModules.kt").asFile
        file.parentFile.mkdirs()
        file.writeText(buildString {
            appendLine("package ${packageName.get()}")
            appendLine("internal fun applicationModules() = listOf<org.koin.core.module.Module>(")
            modules.get().forEach { appendLine("    $it,") }
            appendLine(")")
        })
    }
}
