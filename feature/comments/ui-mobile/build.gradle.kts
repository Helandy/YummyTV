plugins {
    id("yummytv.kmp.compose.library")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.feature.comments.ui.mobile"
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlinx.collections.immutable)
            implementation(libs.koinCore)
            implementation(project(":core:koin-compose"))
            implementation(project(":core:common"))
            implementation(project(":core:designsystem"))
            implementation(project(":core:navigation"))
            implementation(project(":feature:comments:api"))
            implementation(project(":feature:comments:domain"))
            implementation(project(":feature:comments:presentation"))
            implementation(libs.desktopFoundation)
            implementation(libs.desktopMaterial)
            implementation(libs.compose.material.icons.core)
            implementation(libs.compose.material.icons.extended)
            implementation(libs.compose.resources)
            implementation(libs.androidx.paging.compose)
            implementation(libs.coil.compose)
            implementation(libs.jetbrains.navigation3.ui)
            implementation(libs.kotlinx.serialization.json)
        }
        androidMain.dependencies {
            implementation(project.dependencies.platform(libs.androidx.compose.bom))
            implementation(libs.compose.uiToolingPreview)
            implementation(project(":feature:comments:ui-common-android"))
        }
    }
}
