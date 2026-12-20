plugins {
    id("yummytv.desktop.compose")
}

dependencies {
    implementation(libs.koinCore)
    implementation(project(":core:koin-compose"))
    implementation(project(":core:navigation"))
    implementation(project(":core:model"))
    implementation(project(":core:common"))
    implementation(project(":feature:account:domain"))
    implementation(project(":feature:details:presentation"))
    implementation(project(":feature:details:api"))
    implementation(project(":feature:player:api"))
    implementation(project(":feature:video-download:api"))
    implementation(project(":feature:video-download:domain"))
    implementation(project(":feature:video-download:presentation"))
    implementation(project(":core:designsystem-desktop"))
    implementation(libs.kotlinx.collections.immutable)
    implementation(libs.desktopFoundation)
    implementation(libs.desktopMaterial)
    implementation(libs.coil.compose)
    testImplementation(libs.kotlin.test)
}
