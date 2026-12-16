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
            api(project(":core:common"))
            api(libs.kotlinx.coroutines.core)
        }
        jvmMain.dependencies { implementation(libs.koinCore) }
        jvmTest.dependencies { implementation(project(":core:testing")) }
    }
}
