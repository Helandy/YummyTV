plugins {
    id("yummytv.desktop.compose")
}

dependencies {
    implementation(libs.koinCore)
    implementation(project(":core:koin-compose"))
    implementation(project(":core:navigation"))
    implementation(project(":feature:posts:api"))
    implementation(project(":core:common"))
    implementation(project(":feature:posts:presentation"))
    implementation(project(":core:designsystem-desktop"))
    implementation(libs.desktopFoundation)
    implementation(libs.desktopMaterial)
    implementation(project(":feature:posts:domain"))
    implementation(libs.coil.compose)
    implementation(libs.androidx.paging.compose)
}
