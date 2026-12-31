plugins {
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
            api(libs.kotlinx.coroutines.core)
            api(libs.kotlinx.serialization.json)
        }
        jvmTest.dependencies { implementation(project(":core:testing")) }
    }
}
