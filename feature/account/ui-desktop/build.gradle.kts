plugins {
    alias(libs.plugins.kotlin.jvm)
    id("yummytv.compose.multiplatform")
}

kotlin { jvmToolchain(21) }

dependencies {
    implementation(libs.zxing.core)
    implementation(project(":feature:account:presentation"))
    implementation(project(":feature:account:domain"))
    implementation(project(":core:designsystem-desktop"))
    implementation(libs.desktopFoundation)
    implementation(libs.desktopMaterial)
    implementation(libs.androidx.paging.compose)
    implementation(libs.coil.compose)
}
