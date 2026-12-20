plugins {
    id("yummytv.kmp.library")
    id("yummytv.compose.multiplatform")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.core.di"
    }

    sourceSets {
        commonMain.dependencies {
            api(libs.koinCore)
            implementation(libs.multiplatformRuntime)
            api(libs.androidx.lifecycle.viewmodelCompose)
        }
    }
}
