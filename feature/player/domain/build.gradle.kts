plugins {
    id("yummytv.kmp.domain")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(libs.koinCore)
            api(project(":core:model"))
            implementation(project(":core:common"))
            implementation(libs.kotlinx.coroutines.core)
        }
        jvmTest.dependencies {
            implementation(project(":core:testing"))
            implementation(libs.bundles.unit.test)
        }
    }
}
