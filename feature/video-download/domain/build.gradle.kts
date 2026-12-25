plugins {
    alias(libs.plugins.kotlinSerialization)
    id("yummytv.kmp.domain")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(libs.koinCore)
            implementation(libs.kotlinx.serialization.json)
            api(project(":core:model"))
            implementation(project(":core:common"))
            api(libs.kotlinx.coroutines.core)
        }
        jvmMain {
            dependencies { implementation(libs.koinCore) }
        }
        jvmTest {
            dependencies {
                implementation(project(":core:testing"))
                implementation(libs.bundles.unit.test)
            }
        }
    }
}
