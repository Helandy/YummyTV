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
            api(libs.kotlinx.coroutines.core)
            api(project(":core:model"))
            api(project(":feature:catalog:domain"))
            implementation(project(":core:common"))
            implementation(project(":core:preferences:api"))
            implementation(project(":feature:account:domain"))
        }
        jvmTest.dependencies {
            implementation(project(":core:testing"))
            implementation(libs.bundles.unit.test)
            implementation(libs.ktor.client.core)
        }
    }
}
