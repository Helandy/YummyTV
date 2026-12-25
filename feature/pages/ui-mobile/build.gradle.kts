plugins {
    id("yummytv.kmp.compose.library")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.feature.pages.ui.mobile"
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.koinCore)
            implementation(project(":core:koin-compose"))
            implementation(project(":core:designsystem"))
            implementation(project(":core:navigation"))
            implementation(project(":feature:pages:api"))
            implementation(project(":feature:pages:domain"))
            implementation(project(":feature:pages:presentation"))
            implementation(libs.desktopFoundation)
            implementation(libs.desktopMaterial)
            implementation(libs.compose.material.icons.extended)
            implementation(libs.compose.resources)
            implementation(libs.jetbrains.navigation3.ui)
            implementation(libs.kotlinx.serialization.json)
        }
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "su.afk.yummy.tv.feature.pages.ui.mobile.resources"
}
