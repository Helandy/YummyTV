plugins {
    id("yummytv.kmp.library")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.data.watchlater"
        withHostTest { isIncludeAndroidResources = true }
        androidResources.enable = true
    }
    sourceSets {
        commonMain.dependencies {
            implementation(project(":feature:watch-later:domain"))
            implementation(project(":core:common"))
            implementation(libs.koinCore)
            implementation(project(":core:storage"))
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
        named("androidHostTest") {
            dependencies {
                implementation(project(":core:testing"))
                implementation(libs.bundles.unit.test)
            }
        }
    }
}
