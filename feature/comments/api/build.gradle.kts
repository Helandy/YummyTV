plugins {
    id("yummytv.kmp.library")
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.feature.comments.api"
    }
    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:navigation"))
            api(project(":core:model"))
            api(libs.bundles.navigation.serialization)
        }
    }
}
