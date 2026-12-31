plugins {
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.multiplatform)
    id("yummytv.ktlint")
}

kotlin {
    jvmToolchain(21)
    jvm()
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            api(libs.room.common)
            implementation(project(":core:common"))
            api(project(":core:model"))
        }
    }
}
