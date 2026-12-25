plugins {
    id("yummytv.kmp.domain")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(libs.koinCore)
            api(project(":feature:player:domain"))

            implementation(project(":core:common"))
            implementation(project(":core:network:transport"))

            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.ktor.client.core)
            api(libs.kotlinx.serialization.json)
        }
        jvmMain.dependencies {
            compileOnly(libs.org.json)
        }
        jvmTest.dependencies {
            implementation(project(":core:testing"))
            implementation(project(":feature:player:extractor-testing"))
            implementation(libs.bundles.unit.test)
            implementation(libs.ktor.client.mock)
            implementation(libs.ktor.client.encoding)
            implementation(libs.org.json)
        }
    }
}
