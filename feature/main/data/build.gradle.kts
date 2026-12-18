plugins {
    id("yummytv.kmp.library")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.data.main"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
    }
    sourceSets {
        commonMain.dependencies {
            implementation(libs.koinCore)
            implementation(project(":core:common"))
            implementation(project(":core:model"))
            implementation(project(":core:preferences:api"))
            implementation(project(":core:network:transport"))
            implementation(project(":core:storage"))
            implementation(project(":feature:account:domain"))
            implementation(project(":feature:reviews:domain"))
        }
    }
}
