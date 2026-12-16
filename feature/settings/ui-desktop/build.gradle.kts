plugins {
    alias(libs.plugins.kotlin.jvm)
    id("yummytv.compose.multiplatform")
}

kotlin { jvmToolchain(21) }

dependencies {
    implementation(project(":feature:settings:presentation"))
    implementation(project(":feature:settings:api"))
    implementation(project(":core:designsystem-desktop"))
    implementation(project(":feature:settings:data"))
    implementation(libs.desktopFoundation)
    implementation(libs.desktopMaterial)
}
