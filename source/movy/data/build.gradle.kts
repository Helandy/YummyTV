plugins {
    id("yummytv.kmp.jvm")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.source.movy.data"
        withHostTest {}
        androidResources.enable = true
    }
    sourceSets {
        named("jvmMain") {
            dependencies {
                implementation(libs.koinCore)
                implementation(project(":source:availability:domain"))
                implementation(project(":core:model"))
                implementation(project(":core:preferences"))
                implementation(project(":feature:details:domain"))
                implementation(project(":feature:player:domain"))
                implementation(project(":feature:player:extractor"))
                implementation(libs.kotlinx.coroutines.core)
                compileOnly(libs.org.json)
            }
        }
        named("desktopMain") {
            dependencies {
                implementation(libs.org.json)
            }
        }
        named("jvmTest") {
            dependencies {
                implementation(libs.org.json)
                implementation(project(":core:testing"))
                implementation(libs.bundles.unit.test)
            }
        }
    }
}
