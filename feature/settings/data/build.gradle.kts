plugins {
    id("yummytv.kmp.library")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.data.settings"
        withHostTest {}
    }
    sourceSets {
        commonMain.dependencies {
            implementation(project(":feature:settings:domain"))
            implementation(libs.koinCore)
            implementation(project(":core:preferences"))
            implementation(project(":core:preferences:api"))
        }
        named("desktopMain") {
            dependencies {
                implementation(project(":core:model"))
                implementation(project(":core:network:transport"))
                implementation(libs.datastore.preferences.core)
                implementation(libs.okio)
            }
        }
        iosMain.dependencies {
            implementation(project(":core:model"))
            implementation(project(":core:network:transport"))
            implementation(libs.ktor.client.core)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
        }
    }
}
