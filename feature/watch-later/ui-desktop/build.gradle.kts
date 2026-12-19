plugins {
    alias(libs.plugins.kotlin.jvm)
    id("yummytv.compose.multiplatform")
}

kotlin { jvmToolchain(21) }

dependencies {
    implementation(project(":feature:watch-later:presentation"))
    implementation(project(":core:designsystem-desktop"))
    implementation(libs.desktopFoundation)
    implementation(libs.desktopMaterial)
}
