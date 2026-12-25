plugins {
    id("yummytv.kmp.compose.library")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.feature.messages.ui.mobile"
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.koinCore)
            implementation(project(":core:koin-compose"))
            implementation(project(":core:common"))
            implementation(project(":core:designsystem"))
            implementation(project(":core:navigation"))
            implementation(project(":feature:messages:api"))
            implementation(project(":feature:messages:domain"))
            implementation(project(":feature:messages:presentation"))
            implementation(libs.desktopFoundation)
            implementation(libs.desktopMaterial)
            implementation(libs.compose.material.icons.core)
            implementation(libs.compose.material.icons.extended)
            implementation(libs.compose.resources)
            implementation(libs.coil.compose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.androidx.paging.compose)
            implementation(libs.jetbrains.navigation3.ui)
            implementation(libs.kotlinx.serialization.json)
        }
    }
}
