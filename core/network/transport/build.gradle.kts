plugins {
    alias(libs.plugins.kotlinSerialization)
    id("yummytv.kmp.library")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.core.network.transport"
        withHostTest {}
    }
    sourceSets {
        named("jvmTest") {
            dependencies {
                implementation(project(":core:testing"))
                implementation(libs.bundles.unit.test)
                implementation(libs.ktor.client.mock)
            }
        }
        commonMain.dependencies {
            api(libs.ktor.client.core)
            api(libs.ktor.client.contentNegotiation)
            api(libs.ktor.serialization.kotlinxJson)
            implementation(project(":core:common"))
            implementation(project(":core:model"))
            implementation(project(":core:preferences:api"))
        }
        named("jvmMain") {
            dependencies {
                api(libs.okhttp)
                implementation(libs.ktor.client.cio)
                implementation(libs.okhttp.dnsoverhttps)
                implementation(libs.bundles.ktor.client.json)
            }
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
            implementation(libs.koinCore)
        }
        named("desktopMain") {
            dependencies {
                implementation(libs.koinCore)
            }
        }
    }
}
