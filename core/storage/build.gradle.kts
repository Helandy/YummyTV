plugins {
    id("yummytv.kmp.library")
    alias(libs.plugins.ksp)
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    android {
        namespace = "su.afk.yummy.tv.core.storage"
        withHostTest {}
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core:common"))
            api(project(":core:storage:api"))
            implementation(libs.koinCore)
            implementation(project(":core:model"))
            implementation(project(":core:preferences:api"))
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.room.runtime)
        }
        androidMain.dependencies { implementation(project(":core:preferences")) }
        desktopMain.dependencies { implementation(libs.sqlite.bundled) }
        iosMain.dependencies { implementation(libs.sqlite.bundled) }
        named("desktopTest") {
            resources.srcDir("schemas")
            dependencies { implementation(libs.kotlin.test) }
        }
        named("androidHostTest") {
            dependencies {
                implementation(project(":core:testing"))
                implementation(libs.bundles.unit.test)
            }
        }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    add("kspAndroid", libs.room.compiler)
    add("kspDesktop", libs.room.compiler)
    add("kspIosArm64", libs.room.compiler)
    add("kspIosSimulatorArm64", libs.room.compiler)
}
