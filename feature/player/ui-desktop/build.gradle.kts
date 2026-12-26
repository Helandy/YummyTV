plugins {
    id("yummytv.desktop.compose")
}

dependencies {
    implementation(libs.koinCore)
    implementation(project(":core:koin-compose"))
    implementation(project(":core:navigation"))
    implementation(project(":feature:player:api"))
    implementation(project(":feature:player:desktop-engine"))
    implementation(project(":feature:settings:domain"))
    implementation(project(":feature:player:presentation"))
    implementation(project(":core:designsystem-desktop"))
    implementation(libs.desktopFoundation)
    implementation(libs.desktopMaterial)
    implementation(libs.compose.material.icons.core)
    implementation(libs.compose.material.icons.extended)
}
