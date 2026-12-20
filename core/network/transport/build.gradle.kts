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
        named("androidHostTest") {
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
                implementation(libs.okhttp.dnsoverhttps)
                implementation(libs.bundles.ktor.client.json)
            }
        }
        androidMain.dependencies { implementation(libs.ktor.client.okhttp) }
        iosMain.dependencies { implementation(libs.ktor.client.darwin) }
        named("desktopMain") {
            dependencies {
                implementation(libs.ktor.client.cio)
                implementation(libs.koinCore)
            }
        }
    }
}
