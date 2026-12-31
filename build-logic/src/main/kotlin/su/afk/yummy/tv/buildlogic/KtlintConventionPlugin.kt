package su.afk.yummy.tv.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jlleitschuh.gradle.ktlint.KtlintExtension

/** Подключает ktlint-gradle с версией движка из `libs.versions.toml` (синхронизировано с `.githooks/ktlint.sh`). */
class KtlintConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jlleitschuh.gradle.ktlint")
        extensions.configure<KtlintExtension> {
            version.set(libs.findVersion("ktlint-engine").get().requiredVersion)
            android.set(false)
            outputToConsole.set(true)
            ignoreFailures.set(false)
            filter {
                exclude { element ->
                    val normalized = element.file.path.replace('\\', '/')
                    normalized.contains("/build/") || normalized.contains("/generated/")
                }
            }
        }
    }
}
