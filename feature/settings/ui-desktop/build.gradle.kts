plugins {
    alias(libs.plugins.kotlin.jvm)
    id("yummytv.compose.multiplatform")
}

kotlin { jvmToolchain(21) }

dependencies {
    implementation(project(":feature:settings:presentation"))
    implementation(project(":feature:settings:domain"))
    implementation(project(":feature:settings:api"))
    implementation(project(":core:model"))
    implementation(project(":core:preferences:api"))
    implementation(project(":core:designsystem-desktop"))
    implementation(libs.desktopFoundation)
    implementation(libs.desktopMaterial)
}
