plugins {
    id("yummytv.kmp.domain")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(libs.koinCore)
            implementation(project(":source:ashdi:domain"))
            implementation(project(":core:common"))
            implementation(project(":core:network:transport"))

            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.ktor.client.core)
        }
        jvmTest.dependencies {
            implementation(project(":core:testing"))
            implementation(libs.bundles.unit.test.network)
        }
    }
}
