plugins {
    id("yummytv.kmp.jvm")
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.external.opensubtitles"
        withHostTest {}
    }
    sourceSets {
        named("jvmMain") {
            dependencies {
                implementation(libs.koinCore)
                implementation(project(":core:common"))
                implementation(project(":core:model"))
                implementation(project(":core:network:transport"))
                implementation(project(":feature:player:domain"))
                implementation(libs.kotlinx.coroutines.core)
                implementation(libs.kotlinx.serialization.json)
                implementation(libs.ktor.client.core)
            }
        }
        named("jvmTest") {
            dependencies {
                implementation(project(":core:testing"))
                implementation(libs.bundles.unit.test)
                implementation(libs.ktor.client.mock)
            }
        }
    }
}
