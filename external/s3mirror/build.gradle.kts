import su.afk.yummy.tv.buildlogic.buildConfigProperty

plugins {
    id("yummytv.kmp.jvm")
    alias(libs.plugins.kotlinSerialization)
}

val s3MirrorBaseUrlLiteral = buildConfigProperty("yummytv.s3MirrorBaseUrl", "").replace("$", "\\$")
val s3MirrorHeaderNameLiteral = buildConfigProperty("yummytv.s3MirrorHeaderName", "").replace("$", "\\$")
val s3MirrorTokenLiteral = buildConfigProperty("yummytv.s3MirrorToken", "").replace("$", "\\$")
val s3PostersFirstLiteral = buildConfigProperty("yummytv.s3PostersFirst", "false").replace("$", "\\$")
val s3StillsFirstLiteral = buildConfigProperty("yummytv.s3StillsFirst", "false").replace("$", "\\$")

val generateS3MirrorBuildConfig = tasks.register("generateS3MirrorBuildConfig") {
    val outputDir = layout.buildDirectory.dir("generated/source/buildConfig/main/kotlin")
    inputs.property("baseUrl", s3MirrorBaseUrlLiteral)
    inputs.property("headerName", s3MirrorHeaderNameLiteral)
    inputs.property("token", s3MirrorTokenLiteral)
    inputs.property("postersFirst", s3PostersFirstLiteral)
    inputs.property("stillsFirst", s3StillsFirstLiteral)
    outputs.dir(outputDir)
    doLast {
        val out = outputDir.get().asFile.resolve("su/afk/yummy/tv/external/s3mirror/BuildConfig.kt")
        out.parentFile.mkdirs()
        out.writeText(
            """
            package su.afk.yummy.tv.external.s3mirror

            object BuildConfig {
                const val S3_MIRROR_BASE_URL: String = ${inputs.properties["baseUrl"]}
                const val S3_MIRROR_HEADER_NAME: String = ${inputs.properties["headerName"]}
                const val S3_MIRROR_TOKEN: String = ${inputs.properties["token"]}
                const val S3_POSTERS_FIRST: String = ${inputs.properties["postersFirst"]}
                const val S3_STILLS_FIRST: String = ${inputs.properties["stillsFirst"]}
            }
            """.trimIndent() + "\n",
        )
    }
}

kotlin {
    sourceSets.named("jvmMain") {
        kotlin.srcDir(generateS3MirrorBuildConfig)
    }
    android {
        namespace = "su.afk.yummy.tv.external.s3mirror"
        withHostTest {}
    }
    sourceSets {
        named("jvmMain") {
            dependencies {
                implementation(libs.koinCore)
                implementation(project(":core:common"))
                implementation(project(":core:model"))
                implementation(project(":core:network:transport"))
                implementation(libs.kotlinx.coroutines.core)
                implementation(libs.kotlinx.serialization.json)
            }
        }
        named("jvmTest") {
            dependencies {
                implementation(project(":core:testing"))
                implementation(libs.bundles.unit.test)
            }
        }
    }
}
