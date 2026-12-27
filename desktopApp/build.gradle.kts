import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.jvm)
    id("yummytv.compose.multiplatform")
}

kotlin {
    jvmToolchain(21)
    sourceSets.test { kotlin.srcDir("../config/kmp-tests") }
}

val optionalModules = rootProject.subprojects.mapNotNull { candidate ->
    val parts = candidate.path.split(':').drop(1)
    val name = parts.getOrNull(1) ?: return@mapNotNull null
    val suffix = name.replaceFirstChar { it.uppercase() }
    val entry = when {
        parts.first() == "external" && parts.size == 2 -> "external${suffix}Module"
        parts.first() == "source" && name != "zetflix" && parts.size == 3 &&
            parts.last() in setOf("data", "domain") ->
            "source$suffix${parts.last().replaceFirstChar { it.uppercase() }}Module"

        else -> return@mapNotNull null
    }
    candidate.path to "su.afk.yummy.tv.di.${parts.joinToString(".")}.$entry"
}.toMap()

val generateKoinGraph = tasks.register<su.afk.yummy.tv.buildlogic.KoinGraphTask>("generateKoinGraph") {
    modules.set(optionalModules.values.sorted())
    packageName.set("su.afk.yummy.tv.desktop.di")
    outputDirectory.set(layout.buildDirectory.dir("generated/koin"))
}
kotlin.sourceSets.main { kotlin.srcDir(generateKoinGraph) }

dependencies {
    optionalModules.keys.forEach { implementation(project(it)) }
    implementation(project(":feature:player:domain"))
    implementation(project(":feature:player:data"))
    implementation(project(":feature:player:extractor"))
    implementation(project(":feature:player:presentation"))
    implementation(libs.okhttp)
    implementation(project(":core:preferences:api"))
    implementation(project(":feature:glossary:presentation"))
    implementation(project(":feature:update:data"))
    implementation(project(":feature:update:domain"))

    implementation(project(":feature:community:presentation"))
    implementation(project(":core:common"))
    implementation(project(":core:model"))
    implementation(project(":core:thumbnail"))
    implementation(project(":core:navigation"))
    implementation(project(":core:error:api"))
    implementation(project(":core:preferences"))
    implementation(project(":core:storage"))
    implementation(project(":core:network:transport"))
    implementation(project(":feature:schedule:presentation"))
    implementation(project(":feature:catalog:presentation"))
    implementation(project(":feature:home:domain"))
    implementation(project(":feature:home:data"))
    implementation(project(":feature:home:presentation"))
    implementation(project(":feature:library:presentation"))
    implementation(project(":feature:details:domain"))
    implementation(project(":feature:details:data"))
    implementation(project(":feature:details:presentation"))
    implementation(project(":feature:account:api"))
    implementation(project(":feature:account:presentation"))
    implementation(project(":feature:messages:api"))
    implementation(project(":feature:messages:data"))
    implementation(project(":feature:messages:domain"))
    implementation(project(":feature:messages:presentation"))
    implementation(project(":feature:faq:presentation"))
    implementation(project(":feature:pages:presentation"))
    implementation(project(":feature:pages:domain"))
    implementation(project(":feature:pages:data"))
    implementation(project(":feature:comments:domain"))
    implementation(project(":feature:comments:data"))
    implementation(project(":feature:comments:presentation"))
    implementation(project(":feature:reviews:domain"))
    implementation(project(":feature:reviews:data"))
    implementation(project(":feature:reviews:presentation"))
    implementation(project(":feature:posts:data"))
    implementation(project(":feature:posts:domain"))
    implementation(project(":feature:posts:presentation"))
    implementation(project(":feature:bloggers:data"))
    implementation(project(":feature:bloggers:domain"))
    implementation(project(":feature:bloggers:presentation"))
    implementation(project(":feature:account:domain"))
    implementation(project(":feature:catalog:domain"))
    implementation(project(":feature:library:domain"))
    implementation(project(":feature:collection:domain"))
    implementation(project(":feature:collection:data"))
    implementation(project(":feature:collection:presentation"))
    implementation(project(":feature:schedule:domain"))
    implementation(project(":feature:settings:domain"))
    implementation(project(":feature:settings:api"))
    implementation(project(":feature:settings:presentation"))
    implementation(project(":feature:video-download:presentation"))
    implementation(project(":feature:player:desktop-engine"))
    implementation(project(":feature:catalog:data"))
    implementation(project(":feature:library:data"))
    implementation(project(":feature:schedule:data"))
    implementation(compose.desktop.currentOs)
    implementation(libs.desktopMaterial)
    implementation(libs.compose.resources)
    implementation(project(":core:koin-compose"))
    implementation(project(":feature:commonScreen:api"))
    implementation(project(":feature:update:api"))
    implementation(project(":feature:player:api"))
    implementation(project(":feature:main:ui-desktop"))
    implementation(project(":feature:account:ui-desktop"))
    implementation(project(":feature:bloggers:ui-desktop"))
    implementation(project(":feature:catalog:ui-desktop"))
    implementation(project(":feature:collection:ui-desktop"))
    implementation(project(":feature:comments:ui-desktop"))
    implementation(project(":feature:community:ui-desktop"))
    implementation(project(":feature:details:ui-desktop"))
    implementation(project(":feature:faq:ui-desktop"))
    implementation(project(":feature:glossary:ui-desktop"))
    implementation(project(":feature:home:ui-desktop"))
    implementation(project(":feature:library:ui-desktop"))
    implementation(project(":feature:messages:ui-desktop"))
    implementation(project(":feature:pages:ui-desktop"))
    implementation(project(":feature:player:ui-desktop"))
    implementation(project(":feature:posts:ui-desktop"))
    implementation(project(":feature:reviews:ui-desktop"))
    implementation(project(":feature:schedule:ui-desktop"))
    implementation(project(":feature:settings:ui-desktop"))
    implementation(project(":feature:update:ui-desktop"))
    implementation(project(":feature:video-download:ui-desktop"))
    implementation(project(":feature:watch-later:ui-desktop"))
    implementation(project(":feature:main:data"))
    implementation(project(":feature:watching:domain"))
    implementation(project(":feature:watch-later:domain"))
    implementation(project(":feature:watch-later:data"))
    implementation(project(":feature:watch-later:presentation"))
    implementation(project(":feature:video-download:domain"))
    implementation(project(":feature:main:presentation"))
    implementation(project(":feature:account:data"))
    implementation(project(":core:designsystem-desktop"))
    implementation(project(":feature:settings:data"))
    implementation(project(":feature:video-download:data"))
    implementation(libs.coil.compose)
    implementation(libs.coil.network.ktor3)
    implementation(libs.koinCore)
    implementation(libs.datastore.preferences.core)
    implementation(libs.kotlinx.coroutines.swing)
    testImplementation(project(":feature:reviews:api"))
    testImplementation(project(":feature:posts:api"))
    testImplementation(project(":feature:bloggers:api"))
    testImplementation(project(":feature:details:api"))

    testImplementation(project(":feature:faq:api"))
    testImplementation(project(":feature:pages:api"))
    testImplementation(project(":feature:glossary:api"))
    testImplementation(libs.kotlin.test)
    testImplementation(libs.desktopUiTest)
    testImplementation(libs.ktor.client.mock)
    testImplementation(libs.kotlinx.coroutines.test)
}

compose.desktop {
    application {
        mainClass = "su.afk.yummy.tv.desktop.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Exe, TargetFormat.Msi, TargetFormat.Deb, TargetFormat.Rpm)
            packageName = "YummyTV"
            packageVersion = providers.gradleProperty("yummytv.versionName").get()
                .substringBefore('-').split('.').take(3).plus("0").take(3).joinToString(".")
            modules("java.desktop", "java.net.http", "java.prefs", "jdk.crypto.ec", "jdk.httpserver", "jdk.unsupported")
            val vlcResources = project.layout.projectDirectory.dir("vlc-resources")
            if (vlcResources.asFile.isDirectory) {
                appResourcesRootDir.set(vlcResources)
            }
            macOS {
                bundleID = "su.afk.yummy.desktop"
                iconFile.set(project.file("src/main/resources/icon.icns"))
                infoPlist {
                    extraKeysRawXml = """
                        <key>CFBundleURLTypes</key>
                        <array><dict>
                        <key>CFBundleURLName</key><string>su.afk.yummy.desktop</string>
                        <key>CFBundleURLSchemes</key><array><string>yummytv</string></array>
                        </dict></array>
                        <key>NSCameraUsageDescription</key><string>Scan a pairing QR code</string>
                    """.trimIndent()
                }
            }
            windows {
                upgradeUuid = "76334c22-a62c-4c65-9854-47b6bf0301f7"
                iconFile.set(project.file("src/main/resources/icon.ico"))
            }
            linux {
                iconFile.set(project.file("src/main/resources/icon.png"))
            }
        }
    }
}

tasks.processResources {
    val versionName = providers.gradleProperty("yummytv.versionName").get()
    inputs.property("versionName", versionName)
    filesMatching("yummytv-version.txt") { expand("versionName" to versionName) }
}
