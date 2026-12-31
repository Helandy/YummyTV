import java.util.Properties

plugins {
    alias(libs.plugins.multiplatform)
    alias(libs.plugins.kotlinSerialization)
    id("yummytv.ktlint")
}

val yaniApplicationTokenValue = Properties().apply {
    rootDir.resolve("local.properties").takeIf { it.isFile }?.reader()?.use(::load)
}.getProperty("yummytv.yaniApplicationToken").orEmpty().trim()

val yaniApplicationTokenLiteral = "\"" + yaniApplicationTokenValue
    .replace("\\", "\\\\")
    .replace("\"", "\\\"")
    .replace("$", "\\$") + "\""

val generateYaniApplicationTokenConfig = tasks.register("generateYaniApplicationTokenConfig") {
    val outputDir = layout.buildDirectory.dir("generated/source/buildConfig/main/kotlin")
    inputs.property("token", yaniApplicationTokenLiteral)
    outputs.dir(outputDir)
    doLast {
        val out = outputDir.get().asFile.resolve("su/afk/yummy/tv/core/model/settings/YaniApplicationToken.kt")
        out.parentFile.mkdirs()
        out.writeText(
            """
            package su.afk.yummy.tv.core.model.settings

            /** Встроенный публичный токен приложения (из `local.properties`, ключ `yummytv.yaniApplicationToken`). */
            object YaniApplicationToken {
                const val DEFAULT: String = ${inputs.properties["token"]}
            }
            """.trimIndent() + "\n",
        )
    }
}

kotlin {
    jvmToolchain(21)
    jvm()
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain {
            kotlin.srcDir(generateYaniApplicationTokenConfig)
            dependencies {
                implementation(libs.okio)
                api(libs.kotlinx.serialization.json)
                api(libs.compose.resources)
                implementation(project(":core:common"))
                implementation(libs.ktor.client.core)
            }
        }
        jvmTest.dependencies { implementation(project(":core:testing")) }
    }
}
