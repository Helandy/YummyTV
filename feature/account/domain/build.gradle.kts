plugins {
    id("yummytv.kmp.domain")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(libs.ktor.client.core)
            implementation(libs.koinCore)
            api(project(":core:model"))
            api(libs.kotlinx.coroutines.core)
        }
        jvmTest.dependencies {
            implementation(project(":core:testing"))
            implementation(libs.bundles.unit.test)
        }
    }
}
