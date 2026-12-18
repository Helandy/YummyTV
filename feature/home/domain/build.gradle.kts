plugins {
    id("yummytv.kmp.domain")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(libs.koinCore)
            implementation(project(":core:model"))
            implementation(project(":core:common"))
            implementation(project(":feature:account:domain"))
            implementation(project(":feature:library:domain"))
            implementation(project(":feature:schedule:domain"))
            implementation(libs.kotlinx.coroutines.core)
        }
        jvmTest.dependencies {
            implementation(project(":core:testing"))
            implementation(libs.bundles.unit.test)
        }
    }
}
