plugins {
    id("yummytv.kmp.library")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.source.mikai.data"
        withHostTest {}
        androidResources.enable = true
    }
    sourceSets {
        commonMain {
            dependencies {
                implementation(libs.koinCore)
                implementation(project(":source:ashdi:domain"))
                implementation(project(":source:fenix:domain"))
                implementation(project(":source:moon:domain"))
                implementation(project(":source:availability:domain"))
                implementation(project(":core:common"))
                implementation(project(":core:model"))
                implementation(project(":feature:details:domain"))
                implementation(project(":feature:player:domain"))
                implementation(libs.kotlinx.coroutines.core)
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
