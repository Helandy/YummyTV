plugins {
    alias(libs.plugins.kotlinSerialization)
    id("yummytv.kmp.library")
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.data.update"
        withHostTest { isIncludeAndroidResources = true }
        androidResources.enable = true
    }
    sourceSets {
        commonMain.dependencies {
            implementation(libs.koinCore)
            implementation(libs.ktor.client.core)
            implementation(project(":core:common"))
            implementation(project(":feature:update:domain"))
            implementation(libs.kotlinx.serialization.json)
        }
        commonTest.dependencies {
            implementation(libs.ktor.client.mock)
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
        named("jvmMain") {
            dependencies {
                implementation(libs.jsoup)
            }
        }
        named("desktopMain") {
            dependencies {
                implementation(libs.koinCore)
            }
        }
        androidMain.dependencies {
            implementation(project.dependencies.platform(libs.androidx.compose.bom))
            implementation(libs.koinCore)
            implementation(libs.work.runtime.ktx)
            implementation(project(":core:featuretoggle"))
            implementation(project(":core:network"))
            implementation(libs.androidx.core.ktx)
            implementation(libs.androidx.lifecycle.process)
            implementation(libs.kotlinx.coroutines.android)
        }
        named("androidHostTest") {
            dependencies {
                implementation(project(":core:testing"))
            }
        }
    }
}
