plugins {
    id("yummytv.kmp.library")
    id("yummytv.compose.multiplatform")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.core.navigation"
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core:model"))
            implementation(libs.koinCore)
            implementation(libs.desktopFoundation)
            implementation(libs.desktopMaterial)
            api(libs.jetbrains.navigation3.ui)
            implementation(libs.androidx.navigation3.viewmodel)
        }
    }
}
