plugins {
    id("yummytv.kmp.library")
    id("yummytv.compose.multiplatform")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.feature.playersetup.presentation"
        androidResources.enable = true
    }
    sourceSets {
        commonMain.dependencies {
            api(libs.compose.resources)
            implementation(libs.koinCore)
            implementation(project(":core:error:api"))
            implementation(project(":core:model"))
            api(project(":core:mvi"))
            implementation(project(":core:navigation"))
            implementation(project(":core:preferences"))
            implementation(project(":feature:settings:api"))
            implementation(libs.kotlinx.coroutines.core)
        }
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "su.afk.yummy.tv.feature.playersetup.resources"
}
