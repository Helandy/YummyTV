plugins {
    id("yummytv.kmp.jvm")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.source.alloha.data"
        withHostTest {}
    }
    sourceSets {
        named("jvmMain") {
            dependencies {
                implementation(libs.koinCore)
                implementation(project(":core:common"))
                implementation(project(":feature:player:domain"))
                implementation(project(":feature:player:extractor"))
                implementation(libs.kotlinx.coroutines.core)
                implementation(libs.okhttp)
                compileOnly(libs.org.json)
            }
        }
        named("desktopMain") {
            dependencies {
                implementation(libs.org.json)
            }
        }
        named("jvmTest") {
            dependencies {
                implementation(project(":core:testing"))
                implementation(libs.bundles.unit.test)
                implementation(project.dependencies.testFixtures(project(":feature:player:extractor")))
                implementation(libs.org.json)
            }
        }
    }
}
