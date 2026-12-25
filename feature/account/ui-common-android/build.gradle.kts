plugins {
    id("yummytv.kmp.compose.library")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.feature.account.ui.common.android"
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.koinCore)
            implementation(project(":core:koin-compose"))
            implementation(project(":core:common"))
            implementation(project(":core:designsystem"))
            implementation(project(":core:model"))
            implementation(project(":feature:account:domain"))
            implementation(project(":feature:account:presentation"))

            implementation(libs.desktopFoundation)
            implementation(libs.desktopMaterial)
            implementation(libs.compose.resources)
            api(libs.kotlinx.collections.immutable)
        }
    }
}
