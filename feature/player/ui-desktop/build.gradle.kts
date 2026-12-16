plugins {
    alias(libs.plugins.kotlin.jvm)
    id("yummytv.compose.multiplatform")
}

kotlin { jvmToolchain(21) }

dependencies {
    implementation(project(":source:dreamerscast:parser"))
    implementation(project(":feature:player:desktop-engine"))
    implementation(project(":core:designsystem-desktop"))
    implementation(libs.desktopFoundation)
    implementation(libs.desktopMaterial)
}
