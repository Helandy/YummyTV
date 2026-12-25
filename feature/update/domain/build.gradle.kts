plugins {
    id("yummytv.kmp.domain")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(libs.koinCore)
            api(project(":core:common"))
            api(libs.kotlinx.coroutines.core)
        }
        jvmMain.dependencies { implementation(libs.koinCore) }
        jvmTest.dependencies { implementation(project(":core:testing")) }
    }
}
