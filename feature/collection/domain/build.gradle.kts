plugins {
    id("yummytv.kmp.domain")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(libs.koinCore)
            api(project(":core:model"))
            implementation(libs.kotlinx.coroutines.core)
        }
        jvmTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}
