plugins {
    id("yummytv.kmp.compose.library")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.feature.player.ui.common"
    }

    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.collections.immutable)
            implementation(project(":core:common"))
            implementation(project(":core:designsystem"))
            implementation(project(":core:model"))
            implementation(project(":core:preferences"))
            implementation(project(":feature:player:api"))
            implementation(project(":feature:player:domain"))
            implementation(project(":feature:player:presentation"))

            implementation(libs.desktopFoundation)
            implementation(libs.desktopMaterial)
            implementation(libs.compose.material.icons.core)
            implementation(libs.compose.material.icons.extended)
            implementation(libs.compose.resources)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.coil.compose)
        }
    }
}
