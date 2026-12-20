plugins {
    id("yummytv.desktop.compose")
}

dependencies {
    implementation(libs.koinCore)
    implementation(project(":core:koin-compose"))
    implementation(project(":core:navigation"))
    implementation(project(":feature:catalog:api"))
    implementation(project(":feature:details:api"))
    implementation(project(":core:model"))
    implementation(project(":feature:catalog:domain"))
    implementation(project(":core:designsystem-desktop"))
    implementation(project(":feature:catalog:presentation"))
    implementation(libs.androidx.paging.compose)
    implementation(libs.desktopFoundation)
    implementation(libs.desktopMaterial)
    implementation(libs.coil.compose)
}
