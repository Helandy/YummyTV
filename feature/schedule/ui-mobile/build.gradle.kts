plugins {
    id("yummytv.kmp.compose.library")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.feature.schedule.ui.mobile"
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.koinCore)
            implementation(project(":core:koin-compose"))
            implementation(project(":core:designsystem"))
            implementation(project(":core:model"))
            implementation(project(":core:navigation"))
            implementation(project(":feature:schedule:api"))
            implementation(project(":feature:schedule:domain"))
            implementation(project(":feature:schedule:presentation"))

            implementation(libs.desktopFoundation)
            implementation(libs.desktopMaterial)
            implementation(libs.compose.material.icons.core)
            implementation(libs.jetbrains.navigation3.ui)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.coil.compose)
        }
        androidMain.dependencies {
            implementation(project.dependencies.platform(libs.androidx.compose.bom))
            implementation(libs.compose.uiToolingPreview)
        }
    }
}
