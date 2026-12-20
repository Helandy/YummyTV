plugins {
    id("yummytv.kmp.library")
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.feature.player.api"
    }
    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:navigation"))
            implementation(project(":core:model"))
            implementation(project(":core:common"))
            api(libs.bundles.navigation.serialization)
        }
    }
}
