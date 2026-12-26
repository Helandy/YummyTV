plugins {
    id("yummytv.kmp.domain")
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(libs.koinCore)
            implementation(project(":core:common"))
            implementation(project(":feature:player:domain"))
            implementation(project(":feature:player:extractor"))
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.ktor.client.core)
        }
        iosMain.dependencies {
            implementation(libs.ktor.server.core)
            implementation(libs.ktor.server.cio)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        jvmTest.dependencies {
            implementation(project(":core:testing"))
            implementation(libs.bundles.unit.test)
            implementation(project(":feature:player:extractor-testing"))
            implementation(libs.org.json)
        }
    }
}
