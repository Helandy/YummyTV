plugins {
    id("yummytv.kmp.compose.library")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.feature.main.api"
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.multiplatformRuntime)
        }
    }
}
