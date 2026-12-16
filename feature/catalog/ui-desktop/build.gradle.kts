plugins {
    alias(libs.plugins.kotlin.jvm)
    id("yummytv.compose.multiplatform")
}

kotlin { jvmToolchain(21) }

dependencies {
    implementation(project(":core:model"))
    implementation(project(":feature:catalog:domain"))
    implementation(project(":core:designsystem-desktop"))
    implementation(project(":feature:catalog:presentation"))
    implementation(libs.androidx.paging.compose)
    implementation(libs.desktopFoundation)
    implementation(libs.desktopMaterial)
    implementation(libs.coil.compose)
}
