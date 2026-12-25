plugins {
    id("yummytv.kmp.library")
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.source.movy.data"
        withHostTest {}
        androidResources.enable = true
    }
    sourceSets {
        commonMain {
            dependencies {
                implementation(libs.koinCore)
                implementation(project(":source:availability:domain"))
                implementation(project(":core:common"))
                implementation(project(":core:model"))
                implementation(project(":core:preferences"))
                implementation(project(":feature:details:domain"))
                implementation(project(":feature:player:domain"))
                implementation(project(":feature:player:extractor"))
                implementation(libs.kotlinx.coroutines.core)
                implementation(libs.kotlinx.serialization.json)
                implementation(libs.ktor.client.core)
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
