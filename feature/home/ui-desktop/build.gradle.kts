plugins {
    id("yummytv.desktop.compose")
}

dependencies {
    implementation(libs.koinCore)
    implementation(project(":core:koin-compose"))
    implementation(project(":core:navigation"))
    implementation(project(":feature:home:api"))
    implementation(project(":feature:catalog:api"))
    implementation(project(":feature:details:api"))
    implementation(project(":feature:posts:api"))
    implementation(project(":feature:bloggers:api"))
    implementation(project(":feature:reviews:api"))
    implementation(project(":core:model"))
    implementation(project(":feature:home:domain"))
    implementation(project(":feature:home:presentation"))
    implementation(project(":core:designsystem-desktop"))
    implementation(libs.desktopFoundation)
    implementation(libs.desktopMaterial)
    implementation(libs.coil.compose)
    implementation(libs.compose.material.icons.core)
    testImplementation(libs.kotlin.test)
}
