plugins {
    alias(libs.plugins.kotlin.jvm)
    id("yummytv.compose.multiplatform")
}

kotlin { jvmToolchain(21) }

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:paging"))
    implementation(project(":feature:comments:domain"))
    implementation(project(":feature:comments:presentation"))
    implementation(project(":feature:reviews:domain"))
    implementation(project(":feature:reviews:presentation"))
    implementation(project(":core:designsystem-desktop"))
    implementation(libs.androidx.paging.compose)
    implementation(libs.desktopFoundation)
    implementation(libs.desktopMaterial)
}
