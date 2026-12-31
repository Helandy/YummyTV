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
        jvmTest.dependencies { implementation(project(":core:testing")) }
        commonMain.dependencies {
            api(libs.androidx.paging.common)
            implementation(project(":core:common"))
        }
    }
}
