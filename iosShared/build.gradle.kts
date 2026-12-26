import su.afk.yummy.tv.buildlogic.buildConfigSecret

plugins {
    alias(libs.plugins.multiplatform)
    id("yummytv.compose.multiplatform")
}

val appVersionName = providers.gradleProperty("yummytv.versionName").get()
val appMetricaApiKeyLiteral = buildConfigSecret("yummytv.appmetricaApiKey").replace("$", "\\$")
val varioqubClientIdLiteral = buildConfigSecret("yummytv.varioqubClientId").replace("$", "\\$")

val generateIosBuildInfo by tasks.registering {
    val version = appVersionName
    val appMetricaApiKey = appMetricaApiKeyLiteral
    val varioqubClientId = varioqubClientIdLiteral
    val outputDir = layout.buildDirectory.dir("generated/iosBuildInfo/kotlin")
    inputs.property("version", version)
    inputs.property("appMetricaApiKey", appMetricaApiKey)
    inputs.property("varioqubClientId", varioqubClientId)
    outputs.dir(outputDir)
    doLast {
        val file = outputDir.get().file("su/afk/yummy/tv/ios/IosBuildInfo.kt").asFile
        file.parentFile.mkdirs()
        file.writeText(
            """
            package su.afk.yummy.tv.ios

            internal object IosBuildInfo {
                const val VERSION_NAME: String = "$version"
                const val APPMETRICA_API_KEY: String = $appMetricaApiKey
                const val VARIOQUB_CLIENT_ID: String = $varioqubClientId
            }
            """.trimIndent() + "\n",
        )
    }
}

kotlin {
    jvmToolchain(21)

    listOf(
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "YummyKit"
            isStatic = true
            export(project(":core:analytics"))
            export(project(":core:featuretoggle"))
        }
    }

    sourceSets {
        commonMain {
            kotlin.srcDir(generateIosBuildInfo)
            dependencies {
                implementation(project(":core:common"))
                api(project(":core:analytics"))
                api(project(":core:featuretoggle"))
                implementation(project(":core:model"))
                implementation(project(":core:mvi"))
                implementation(project(":core:error:api"))
                implementation(project(":core:navigation"))
                implementation(project(":core:network:transport"))
                implementation(project(":core:preferences:api"))
                implementation(project(":core:preferences"))
                implementation(project(":core:storage:api"))
                implementation(project(":core:storage"))
                implementation(project(":core:designsystem-theme"))
                implementation(project(":core:designsystem"))
                implementation(project(":core:koin-compose"))
                implementation(project(":core:platform-actions"))
                implementation(project(":core:thumbnail"))

                // Feature APIs
                implementation(project(":feature:account:api"))
                implementation(project(":feature:bloggers:api"))
                implementation(project(":feature:catalog:api"))
                implementation(project(":feature:collection:api"))
                implementation(project(":feature:comments:api"))
                implementation(project(":feature:commonScreen:api"))
                implementation(project(":feature:community:api"))
                implementation(project(":feature:details:api"))
                implementation(project(":feature:faq:api"))
                implementation(project(":feature:glossary:api"))
                implementation(project(":feature:home:api"))
                implementation(project(":feature:library:api"))
                implementation(project(":feature:main:api"))
                implementation(project(":feature:messages:api"))
                implementation(project(":feature:pages:api"))
                implementation(project(":feature:player:api"))
                implementation(project(":feature:playersetup:api"))
                implementation(project(":feature:posts:api"))
                implementation(project(":feature:reviews:api"))
                implementation(project(":feature:schedule:api"))
                implementation(project(":feature:settings:api"))
                implementation(project(":feature:update:api"))
                implementation(project(":feature:video-download:api"))
                implementation(project(":feature:watch-later:api"))

                // Feature Domains
                implementation(project(":feature:account:domain"))
                implementation(project(":feature:bloggers:domain"))
                implementation(project(":feature:catalog:domain"))
                implementation(project(":feature:collection:domain"))
                implementation(project(":feature:comments:domain"))
                implementation(project(":feature:details:domain"))
                implementation(project(":feature:home:domain"))
                implementation(project(":feature:library:domain"))
                implementation(project(":feature:messages:domain"))
                implementation(project(":feature:pages:domain"))
                implementation(project(":feature:player:domain"))
                implementation(project(":feature:posts:domain"))
                implementation(project(":feature:reviews:domain"))
                implementation(project(":feature:schedule:domain"))
                implementation(project(":feature:settings:domain"))
                implementation(project(":feature:update:domain"))
                implementation(project(":feature:video-download:domain"))
                implementation(project(":feature:watch-later:domain"))
                implementation(project(":feature:watching:domain"))

                // Feature Data (KMP)
                implementation(project(":feature:account:data"))
                implementation(project(":feature:bloggers:data"))
                implementation(project(":feature:catalog:data"))
                implementation(project(":feature:collection:data"))
                implementation(project(":feature:comments:data"))
                implementation(project(":feature:details:data"))
                implementation(project(":feature:home:data"))
                implementation(project(":feature:library:data"))
                implementation(project(":feature:main:data"))
                implementation(project(":feature:messages:data"))
                implementation(project(":feature:pages:data"))
                implementation(project(":feature:player:extractor"))
                implementation(project(":feature:player:data"))
                implementation(project(":feature:posts:data"))
                implementation(project(":feature:reviews:data"))
                implementation(project(":feature:schedule:data"))
                implementation(project(":feature:settings:data"))
                implementation(project(":feature:update:data"))
                implementation(project(":feature:video-download:data"))
                implementation(project(":feature:watch-later:data"))

                // Feature Presentations (KMP)
                implementation(project(":feature:account:presentation"))
                implementation(project(":feature:bloggers:presentation"))
                implementation(project(":feature:catalog:presentation"))
                implementation(project(":feature:collection:presentation"))
                implementation(project(":feature:comments:presentation"))
                implementation(project(":feature:community:presentation"))
                implementation(project(":feature:details:presentation"))
                implementation(project(":feature:faq:presentation"))
                implementation(project(":feature:glossary:presentation"))
                implementation(project(":feature:home:presentation"))
                implementation(project(":feature:library:presentation"))
                implementation(project(":feature:main:presentation"))
                implementation(project(":feature:messages:presentation"))
                implementation(project(":feature:pages:presentation"))
                implementation(project(":feature:player:presentation"))
                implementation(project(":feature:player:ui-common"))
                implementation(project(":feature:playersetup:presentation"))
                implementation(project(":feature:posts:presentation"))
                implementation(project(":feature:reviews:presentation"))
                implementation(project(":feature:schedule:presentation"))
                implementation(project(":feature:settings:presentation"))
                implementation(project(":feature:update:presentation"))
                implementation(project(":feature:video-download:presentation"))
                implementation(project(":feature:watch-later:presentation"))

                // All 22 Feature UI-Mobile Modules
                implementation(project(":feature:account:ui-mobile"))
                implementation(project(":feature:bloggers:ui-mobile"))
                implementation(project(":feature:catalog:ui-mobile"))
                implementation(project(":feature:collection:ui-mobile"))
                implementation(project(":feature:comments:ui-mobile"))
                implementation(project(":feature:community:ui-mobile"))
                implementation(project(":feature:details:ui-mobile"))
                implementation(project(":feature:faq:ui-mobile"))
                implementation(project(":feature:glossary:ui-mobile"))
                implementation(project(":feature:home:ui-mobile"))
                implementation(project(":feature:library:ui-mobile"))
                implementation(project(":feature:main:ui-mobile"))
                implementation(project(":feature:messages:ui-mobile"))
                implementation(project(":feature:pages:ui-mobile"))
                implementation(project(":feature:player:ui-mobile"))
                implementation(project(":feature:playersetup:ui-mobile"))
                implementation(project(":feature:posts:ui-mobile"))
                implementation(project(":feature:reviews:ui-mobile"))
                implementation(project(":feature:schedule:ui-mobile"))
                implementation(project(":feature:settings:ui-mobile"))
                implementation(project(":feature:video-download:ui-mobile"))
                implementation(project(":feature:watch-later:ui-mobile"))

                // Stream extractors & alternative sources (KMP)
                implementation(project(":source:availability:domain"))
                findProject(":source:availability:data")?.let { implementation(it) }
                findProject(":external:s3mirror")?.let { implementation(it) }
                findProject(":external:tenrai")?.let { implementation(it) }
                findProject(":external:opensubtitles")?.let { implementation(it) }
                implementation(project(":source:kodik:data"))
                implementation(project(":source:alloha:data"))
                implementation(project(":source:cvh:data"))
                implementation(project(":source:sibnet:data"))
                implementation(project(":source:vk:data"))
                implementation(project(":source:rutube:data"))
                implementation(project(":source:aksor:data"))
                implementation(project(":source:zedfilm:data"))
                findProject(":source:ashdi:domain")?.let { implementation(it) }
                findProject(":source:ashdi:data")?.let { implementation(it) }
                findProject(":source:fenix:domain")?.let { implementation(it) }
                findProject(":source:fenix:data")?.let { implementation(it) }
                findProject(":source:moon:domain")?.let { implementation(it) }
                findProject(":source:moon:data")?.let { implementation(it) }
                findProject(":source:ailiberty:domain")?.let { implementation(it) }
                findProject(":source:ailiberty:data")?.let { implementation(it) }
                findProject(":source:amedia:domain")?.let { implementation(it) }
                findProject(":source:amedia:data")?.let { implementation(it) }
                findProject(":source:aniboom:domain")?.let { implementation(it) }
                findProject(":source:aniboom:data")?.let { implementation(it) }
                findProject(":source:anidub:domain")?.let { implementation(it) }
                findProject(":source:anidub:data")?.let { implementation(it) }
                findProject(":source:anilibria:domain")?.let { implementation(it) }
                findProject(":source:anilibria:data")?.let { implementation(it) }
                findProject(":source:anime4k:domain")?.let { implementation(it) }
                findProject(":source:anime4k:data")?.let { implementation(it) }
                findProject(":source:animebesst:domain")?.let { implementation(it) }
                findProject(":source:animebesst:data")?.let { implementation(it) }
                findProject(":source:animeon:domain")?.let { implementation(it) }
                findProject(":source:animeon:data")?.let { implementation(it) }
                findProject(":source:animevost:domain")?.let { implementation(it) }
                findProject(":source:animevost:data")?.let { implementation(it) }
                findProject(":source:anistar:domain")?.let { implementation(it) }
                findProject(":source:anistar:data")?.let { implementation(it) }
                findProject(":source:collaps:domain")?.let { implementation(it) }
                findProject(":source:collaps:data")?.let { implementation(it) }
                findProject(":source:dreamerscast:domain")?.let { implementation(it) }
                findProject(":source:dreamerscast:data")?.let { implementation(it) }
                findProject(":source:mikai:data")?.let { implementation(it) }
                findProject(":source:movy:data")?.let { implementation(it) }
                findProject(":source:sameband:domain")?.let { implementation(it) }
                findProject(":source:sameband:data")?.let { implementation(it) }
                findProject(":source:studiomir:domain")?.let { implementation(it) }
                findProject(":source:studiomir:data")?.let { implementation(it) }
                findProject(":source:torrent:domain")?.let { implementation(it) }
                findProject(":source:torrent:data")?.let { implementation(it) }
                findProject(":source:zetflix:domain")?.let { implementation(it) }
                findProject(":source:zetflix:data")?.let { implementation(it) }
                findProject(":source:yummyplayer:data")?.let { implementation(it) }

                implementation(libs.koinCore)
                implementation(libs.desktopFoundation)
                implementation(libs.desktopMaterial)
                implementation(libs.compose.resources)
                implementation(libs.jetbrains.navigation3.ui)
                implementation(libs.coil.compose)
                implementation(libs.coil.network.ktor3)
                implementation(libs.okio)
                implementation(libs.ktor.client.core)
                implementation(libs.ktor.client.darwin)
            }
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

val repoRootDir = layout.projectDirectory.dir("..").asFile

tasks.register<Exec>("assembleIosDebugIpa") {
    group = "build"
    description = "Builds unsigned Debug YummyTV IPA for iOS devices (iosArm64)."
    workingDir = repoRootDir
    commandLine("bash", "scripts/build-ios-ipa.sh", "debug")
}

tasks.register<Exec>("assembleIosReleaseIpa") {
    group = "build"
    description = "Builds unsigned Release YummyTV IPA for iOS devices (iosArm64)."
    workingDir = repoRootDir
    commandLine("bash", "scripts/build-ios-ipa.sh", "release")
}
