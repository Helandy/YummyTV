plugins {
    id("yummytv.kmp.library")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.core.error.api"
    }
    sourceSets {
        commonMain.dependencies { api(project(":core:model")) }
        androidMain.dependencies { api(libs.jetbrains.navigation3.ui) }
    }
}
