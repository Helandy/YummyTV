plugins {
    id("yummytv.kmp.jvm")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.core.thumbnail"
        withHostTest {}
    }
    sourceSets {
        named("jvmMain") {
            dependencies {
                api(project(":core:model"))
                api(project(":core:common"))
                api(libs.coil.core)
                api(libs.ktor.client.core)
            }
        }
        named("jvmTest") {
            dependencies {
                implementation(project(":core:testing"))
                implementation(libs.bundles.unit.test)
                implementation(libs.ktor.client.mock)
            }
        }
    }
}
