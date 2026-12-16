plugins {
    alias(libs.plugins.multiplatform)
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    jvmToolchain(21)
    jvm()
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            implementation(libs.okio)
            api(libs.kotlinx.serialization.json)
            api(libs.compose.resources)
            implementation(project(":core:common"))
            implementation(libs.ktor.client.core)
        }
        jvmTest.dependencies { implementation(project(":core:testing")) }
    }
}
