plugins {
    id("yummytv.kmp.library")
    id("yummytv.compose.multiplatform")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.core.designsystem.theme"
        androidResources.enable = true
    }
    sourceSets {
        commonMain.dependencies {
            api(project(":core:model"))
            api(libs.compose.resources)
            implementation(libs.desktopFoundation)
            implementation(libs.desktopMaterial)
        }
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "su.afk.yummy.tv.core.designsystem.resources"
}
