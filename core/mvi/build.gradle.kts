plugins {
    id("yummytv.kmp.library")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.core.mvi"
    }
    sourceSets {
        commonMain.dependencies {
            api(project(":core:error:api"))
            api(libs.androidx.lifecycle.viewmodel)
            api(libs.kotlinx.coroutines.core)
        }
        androidMain.dependencies { api(libs.kotlinx.coroutines.android) }
        named("desktopMain") { dependencies { implementation(libs.kotlinx.coroutines.swing) } }
    }
}
