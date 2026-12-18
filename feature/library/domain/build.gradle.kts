plugins {
    id("yummytv.kmp.domain")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(libs.koinCore)
            api(libs.kotlinx.coroutines.core)
            api(project(":core:model"))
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
