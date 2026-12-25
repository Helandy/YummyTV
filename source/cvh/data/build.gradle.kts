plugins {
    id("yummytv.kmp.domain")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(libs.koinCore)
            implementation(project(":core:common"))
            implementation(project(":core:model"))
            implementation(project(":feature:details:domain"))
            implementation(project(":feature:player:domain"))
            implementation(project(":feature:player:extractor"))
            implementation(project(":source:availability:domain"))
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.ktor.client.core)
        }
        jvmTest.dependencies {
            implementation(project(":core:testing"))
            implementation(libs.bundles.unit.test)
            implementation(project(":feature:player:extractor-testing"))
            implementation(libs.org.json)
        }
    }
}
