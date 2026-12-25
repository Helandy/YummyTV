plugins {
    id("yummytv.kmp.compose.library")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.feature.home.ui.mobile"
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.koinCore)
            implementation(project(":core:koin-compose"))
            implementation(project(":core:common"))
            implementation(project(":core:designsystem"))
            implementation(project(":core:model"))
            implementation(project(":core:navigation"))
            implementation(project(":core:storage"))
            implementation(project(":feature:collection:api"))
            implementation(project(":feature:details:api"))
            implementation(project(":feature:home:api"))
            implementation(project(":feature:home:domain"))
            implementation(project(":feature:home:presentation"))
            implementation(project(":feature:player:api"))
            implementation(project(":feature:settings:api"))
            implementation(libs.desktopFoundation)
            implementation(libs.desktopMaterial)
            implementation(libs.compose.material.icons.core)
            implementation(libs.compose.material.icons.extended)
            implementation(libs.compose.resources)
            implementation(libs.coil.compose)
            implementation(libs.jetbrains.navigation3.ui)
            implementation(libs.kotlinx.serialization.json)
        }
        androidMain.dependencies {
            implementation(project.dependencies.platform(libs.androidx.compose.bom))
            implementation(libs.compose.uiToolingPreview)
        }
    }
}
