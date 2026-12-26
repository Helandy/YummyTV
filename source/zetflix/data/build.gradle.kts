plugins {
    id("yummytv.kmp.library")
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.source.zetflix.data"
        withHostTest {}
        androidResources.enable = true
    }

    sourceSets {
        commonMain {
            dependencies {
                implementation(libs.koinCore)
                implementation(project(":source:zetflix:domain"))
                implementation(project(":source:availability:domain"))
                implementation(project(":core:model"))
                implementation(project(":core:common"))
                implementation(project(":core:network:transport"))
                implementation(project(":feature:details:domain"))
                implementation(project(":feature:player:domain"))
                implementation(libs.kotlinx.coroutines.core)
                implementation(libs.kotlinx.serialization.json)
                implementation(libs.ktor.client.core)
            }
        }
        androidMain {
            dependencies {
                implementation(project(":core:network"))
                implementation(project(":core:utils"))
                implementation(libs.kotlinx.coroutines.android)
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
