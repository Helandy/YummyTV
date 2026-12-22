plugins {
    id("yummytv.kmp.jvm")
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.source.animeon.data"
        withHostTest {}
        androidResources.enable = true
    }
    sourceSets {
        named("jvmMain") {
            dependencies {
                implementation(libs.koinCore)
                implementation(project(":core:common"))
                implementation(project(":source:animeon:domain"))
                implementation(project(":source:ashdi:domain"))
                implementation(project(":source:fenix:domain"))
                implementation(project(":source:moon:domain"))
                implementation(project(":source:availability:domain"))
                implementation(project(":core:model"))
                implementation(project(":core:network:transport"))
                implementation(project(":feature:details:domain"))
                implementation(project(":feature:player:domain"))
                implementation(libs.kotlinx.coroutines.core)
                implementation(libs.kotlinx.serialization.json)
                implementation(libs.ktor.client.core)
            }
        }
        named("jvmTest") {
            dependencies {
                implementation(project(":core:testing"))
                implementation(libs.bundles.unit.test.network)
            }
        }
    }
}
