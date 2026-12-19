import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.jvm)
    id("yummytv.compose.multiplatform")
}

kotlin {
    jvmToolchain(21)
    sourceSets.main { kotlin.srcDir("../core/network/src/jvmMain/kotlin") }
    sourceSets.test { kotlin.srcDir("../config/kmp-tests") }
}

dependencies {
    implementation(libs.okhttp)
    implementation(project(":core:preferences:api"))
    implementation(project(":feature:glossary:presentation"))
    implementation(project(":feature:update:data"))
    implementation(project(":feature:update:domain"))

    implementation(project(":feature:community:presentation"))
    implementation(project(":core:common"))
    implementation(project(":core:model"))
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
    implementation(project(":feature:main:ui-desktop"))
    implementation(project(":feature:library:ui-desktop"))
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
            modules("java.desktop", "java.net.http", "java.prefs", "jdk.crypto.ec", "jdk.unsupported")
            macOS {
                bundleID = "su.afk.yummy.desktop"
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
            windows { upgradeUuid = "76334c22-a62c-4c65-9854-47b6bf0301f7" }
        }
    }
}

tasks.processResources {
    val versionName = providers.gradleProperty("yummytv.versionName").get()
    inputs.property("versionName", versionName)
    filesMatching("yummytv-version.txt") { expand("versionName" to versionName) }
}
