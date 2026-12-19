plugins {
    alias(libs.plugins.kotlin.jvm)
    id("yummytv.compose.multiplatform")
}

kotlin { jvmToolchain(21) }

dependencies {
    implementation(project(":core:paging"))
    implementation(project(":core:model"))
    implementation(libs.androidx.paging.compose)
    implementation(project(":core:common"))
    implementation(project(":feature:reviews:presentation"))
    implementation(project(":core:designsystem-desktop"))
    implementation(libs.desktopFoundation)
    implementation(libs.desktopMaterial)
    implementation(project(":feature:reviews:domain"))
}
