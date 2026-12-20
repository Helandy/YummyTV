plugins {
    id("yummytv.kmp.jvm")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.feature.player.data"
        withHostTest {}
    }
    sourceSets {
        named("jvmMain") {
            dependencies {
                implementation(libs.koinCore)
                implementation(project(":core:common"))
                implementation(project(":core:model"))
                implementation(project(":core:storage"))
                implementation(project(":feature:details:domain"))
                implementation(project(":feature:player:domain"))
                implementation(project(":feature:player:extractor"))
                implementation(libs.kotlinx.coroutines.core)
            }
        }
        named("jvmTest") {
            dependencies {
                implementation(project(":core:testing"))
                implementation(libs.bundles.unit.test)
                implementation(project.dependencies.testFixtures(project(":feature:player:extractor")))
                implementation(libs.ktor.client.mock)
                implementation(libs.ktor.client.encoding)
                implementation(libs.org.json)
            }
        }
    }
}
