plugins {
    alias(libs.plugins.multiplatform)
    id("yummytv.compose.multiplatform")
}

kotlin {
    jvmToolchain(21)

    listOf(
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "YummyKit"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:common"))
            implementation(project(":core:model"))
            implementation(project(":core:mvi"))
            implementation(project(":core:error:api"))
            implementation(project(":core:navigation"))
            implementation(project(":core:network:transport"))
            implementation(project(":core:preferences:api"))
            implementation(project(":core:preferences"))
            implementation(project(":core:storage:api"))
            implementation(project(":core:storage"))
            implementation(project(":core:designsystem-theme"))
            implementation(project(":core:designsystem"))
            implementation(project(":core:koin-compose"))
            implementation(project(":feature:schedule:domain"))
            implementation(project(":feature:schedule:presentation"))
            implementation(project(":feature:schedule:ui-mobile"))
            implementation(libs.koinCore)
            implementation(libs.desktopFoundation)
            implementation(libs.desktopMaterial)
        }
    }
}
