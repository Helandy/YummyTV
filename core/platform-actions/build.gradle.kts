plugins {
    id("yummytv.kmp.library")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.core.platformactions"
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.koinCore)
            implementation(libs.kotlinx.coroutines.core)
        }
    }
}
