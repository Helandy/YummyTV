plugins {
    alias(libs.plugins.multiplatform)
}

kotlin {
    jvmToolchain(21)
    jvm()
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            implementation(libs.koinCore)
            implementation(project(":core:model"))
            implementation(project(":core:common"))
            implementation(project(":feature:details:domain"))
            implementation(project(":feature:home:domain"))
            implementation(project(":feature:player:domain"))
            implementation(project(":feature:video-download:domain"))
        }
        jvmTest.dependencies {
            implementation(project(":core:testing"))
            implementation(libs.bundles.unit.test)
        }
    }
}
