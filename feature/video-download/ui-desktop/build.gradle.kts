plugins {
    alias(libs.plugins.kotlin.jvm)
    id("yummytv.compose.multiplatform")
}

kotlin { jvmToolchain(21) }

dependencies {
    implementation(project(":feature:video-download:presentation"))

    implementation(project(":core:designsystem-desktop"))
    implementation(project(":feature:video-download:data"))
    implementation(libs.desktopFoundation)
    implementation(libs.desktopMaterial)
}
