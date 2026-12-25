plugins {
    id("yummytv.kmp.library")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.source.alloha.data"
        withHostTest {}
    }
    sourceSets {
        commonMain.dependencies {
            implementation(libs.koinCore)
            implementation(project(":core:common"))
            implementation(project(":feature:player:domain"))
            implementation(project(":feature:player:extractor"))
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.ktor.client.core)
        }
        named("jvmMain") {
            dependencies {
                implementation(libs.okhttp)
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
                implementation(project(":core:testing"))
                implementation(libs.bundles.unit.test)
                implementation(project(":feature:player:extractor-testing"))
                implementation(libs.org.json)
            }
        }
    }
}
