plugins {
    alias(libs.plugins.kotlin.jvm)
    id("yummytv.compose.multiplatform")
}

kotlin { jvmToolchain(21) }

dependencies {
    implementation(project(":feature:bloggers:presentation"))
    implementation(project(":core:designsystem-desktop"))
    implementation(libs.desktopFoundation)
    implementation(libs.desktopMaterial)
    implementation(project(":feature:bloggers:domain"))
    implementation(libs.coil.compose)
    implementation(libs.androidx.paging.compose)
}
